'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { app, BrowserWindow, ipcMain, shell, clipboard, safeStorage } = require('electron');

const { AccountStore, offlineUuid } = require('./core/accounts');
const microsoft = require('./core/microsoft');
const { Installer } = require('./core/install');
const { buildCommand, launch, randomToken } = require('./core/launch');

const GAME_VERSION = '26.4';
const LOADER_VERSION = '0.20.1';
const DATA = path.join(app.getPath('appData'), '.phantom');
const SETTINGS_FILE = path.join(DATA, 'launcher.json');
const DEFAULTS = { memoryMb: 4096, javaPath: '', closeOnLaunch: false, clientId: '' };

let win;
let authAbort = null;
let running = null;

const cipher = {
  encrypt: (text) => (safeStorage.isEncryptionAvailable() ? `dpapi:${safeStorage.encryptString(text).toString('base64')}` : `plain:${Buffer.from(text).toString('base64')}`),
  decrypt: (value) => (value.startsWith('dpapi:') ? safeStorage.decryptString(Buffer.from(value.slice(6), 'base64')) : Buffer.from(value.replace(/^plain:/, ''), 'base64').toString()),
};

let accounts;

function settings() {
  try {
    return { ...DEFAULTS, ...JSON.parse(fs.readFileSync(SETTINGS_FILE, 'utf8')) };
  } catch {
    return { ...DEFAULTS };
  }
}

function saveSettings(next) {
  const merged = { ...settings(), ...next };
  merged.memoryMb = Math.max(1024, Math.min(32768, Number(merged.memoryMb) || DEFAULTS.memoryMb));
  fs.mkdirSync(DATA, { recursive: true });
  fs.writeFileSync(SETTINGS_FILE, JSON.stringify(merged, null, 2));
  return merged;
}

function bundledJars() {
  const dir = app.isPackaged ? path.join(process.resourcesPath, 'bundled') : path.join(__dirname, '..', 'bundled');
  return fs.existsSync(dir) ? fs.readdirSync(dir).filter((f) => f.endsWith('.jar')).map((f) => path.join(dir, f)) : [];
}

function send(channel, data) {
  if (win && !win.isDestroyed()) {
    win.webContents.send(channel, data);
  }
}

function createWindow() {
  win = new BrowserWindow({
    width: 1120,
    height: 700,
    minWidth: 960,
    minHeight: 600,
    frame: false,
    show: false,
    backgroundColor: '#07080f',
    title: 'PHANTOM Launcher',
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true },
  });
  win.once('ready-to-show', () => win.show());
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  // Links never open inside the launcher window.
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (e) => e.preventDefault());
}

/** Fresh Minecraft credentials for the chosen account (refreshing Microsoft tokens when needed). */
async function credentials(account) {
  if (account.type === 'offline') {
    return { type: 'offline', name: account.name, uuid: account.uuid || offlineUuid(account.name), accessToken: randomToken() };
  }

  const s = settings();
  const secrets = accounts.secrets(account);

  if (account.expiresAt && account.expiresAt - Date.now() > 10 * 60 * 1000 && secrets.accessToken) {
    return { type: 'microsoft', name: account.name, uuid: account.uuid, accessToken: secrets.accessToken, xuid: account.xuid, clientId: s.clientId };
  }

  const ms = await microsoft.refreshMicrosoft(s.clientId, secrets.refreshToken);
  const login = await microsoft.minecraftLogin(ms.accessToken);
  accounts.updateTokens(account.id, login, ms.refreshToken);
  return { type: 'microsoft', name: login.name, uuid: login.uuid, accessToken: login.accessToken, xuid: login.xuid, clientId: s.clientId };
}

function registerIpc() {
  ipcMain.handle('app:info', () => ({ launcher: app.getVersion(), game: GAME_VERSION, loader: LOADER_VERSION, mods: bundledJars().map((j) => path.basename(j, '.jar')), dataDir: DATA }));
  ipcMain.handle('accounts:list', () => accounts.list());
  ipcMain.handle('accounts:select', (_e, id) => (accounts.select(id), accounts.list()));
  ipcMain.handle('accounts:remove', (_e, id) => (accounts.remove(id), accounts.list()));
  ipcMain.handle('accounts:addOffline', (_e, name) => {
    try {
      accounts.addOffline(String(name || '').trim());
      return { ok: true, accounts: accounts.list() };
    } catch (e) {
      return { ok: false, error: e.message };
    }
  });

  ipcMain.handle('auth:start', async () => {
    authAbort?.abort();
    authAbort = new AbortController();
    const signal = authAbort.signal;
    const clientId = settings().clientId;

    try {
      const code = await microsoft.startDeviceCode(clientId);
      send('auth:status', { state: 'code', userCode: code.userCode, url: code.verificationUri, expiresIn: code.expiresIn });

      (async () => {
        try {
          const ms = await microsoft.pollDeviceCode(clientId, code, signal);
          send('auth:status', { state: 'verifying' });
          const login = await microsoft.minecraftLogin(ms.accessToken);
          accounts.putMicrosoft(login, ms.refreshToken);
          send('auth:status', { state: 'done', name: login.name, accounts: accounts.list() });
        } catch (e) {
          send('auth:status', { state: e.code === 'cancelled' ? 'cancelled' : 'error', error: e.message });
        }
      })();

      return { ok: true };
    } catch (e) {
      return { ok: false, error: e.message };
    }
  });
  ipcMain.handle('auth:cancel', () => authAbort?.abort());

  ipcMain.handle('settings:get', () => settings());
  ipcMain.handle('settings:set', (_e, s) => saveSettings(s));
  ipcMain.handle('game:openFolder', () => shell.openPath(path.join(DATA, 'game')));
  ipcMain.handle('shell:open', (_e, url) => {
    const allowedHosts = ['microsoft.com', 'www.microsoft.com', 'login.live.com', 'aka.ms', 'github.com', 'portal.azure.com', 'help.minecraft.net'];

    try {
      const u = new URL(url);

      if (u.protocol === 'https:' && allowedHosts.includes(u.hostname)) {
        shell.openExternal(u.toString());
      }
    } catch {
      // Ignore malformed links.
    }
  });
  ipcMain.handle('clipboard:write', (_e, text) => clipboard.writeText(String(text)));
  ipcMain.handle('window:minimize', () => win?.minimize());
  ipcMain.handle('window:close', () => win?.close());

  ipcMain.handle('game:play', async () => {
    if (running) {
      return { ok: false, error: 'O jogo já está aberto.' };
    }

    const account = accounts.selected();

    if (!account) {
      return { ok: false, error: 'Adicione uma conta antes de jogar.' };
    }

    if (account.type === 'offline' && !accounts.offlineAllowed()) {
      return { ok: false, error: 'Para jogar offline, entre antes com uma conta Microsoft que tenha o Minecraft.' };
    }

    const s = settings();
    const gameDir = path.join(DATA, 'game');
    const installer = new Installer(DATA, { onProgress: (p) => send('game:progress', p), log: (l) => send('game:log', l) });

    try {
      send('game:state', { state: 'installing' });
      const prepared = await installer.prepare({ gameVersion: GAME_VERSION, loaderVersion: LOADER_VERSION, gameDir, bundledJars: bundledJars(), javaPath: s.javaPath || undefined });
      send('game:progress', { phase: 'auth', done: 0, total: 1 });
      const creds = await credentials(account);
      const command = buildCommand(prepared, { account: creds, gameDir, memoryMb: s.memoryMb, launcherVersion: app.getVersion(), env: installer.env });
      send('game:progress', { phase: 'launch', done: 1, total: 1 });
      running = launch(prepared.java, command, { cwd: gameDir, onLine: (l) => send('game:log', l), secrets: [creds.accessToken] });
      send('game:state', { state: 'running' });

      if (s.closeOnLaunch) {
        setTimeout(() => win?.hide(), 1500);
      }

      running.on('exit', (code) => {
        running = null;
        if (!win || win.isDestroyed()) {
          app.quit();
          return;
        }

        send('game:state', { state: 'stopped', code });
        win.show();
      });
      return { ok: true };
    } catch (e) {
      send('game:state', { state: 'error', error: e.message });
      return { ok: false, error: e.message };
    }
  });
}

app.whenReady().then(() => {
  accounts = new AccountStore(path.join(DATA, 'accounts.json'), cipher);
  registerIpc();
  createWindow();
});

app.on('window-all-closed', () => {
  if (!running) {
    app.quit();
  }
});
