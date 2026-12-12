'use strict';

// End-to-end check of the install and launch pipeline used by the launcher, run in CI.
// Downloads Minecraft, Fabric, Java and mods exactly like the app, starts the game with a
// local test identity and waits until the PHANTOM core reports that it started.
const fs = require('node:fs');
const path = require('node:path');
const { Installer } = require('../src/core/install');
const { buildCommand, launch } = require('../src/core/launch');
const { offlineUuid } = require('../src/core/accounts');

const root = process.argv[2] || path.join(__dirname, '..', '.smoke');
const timeoutMs = Number(process.env.SMOKE_TIMEOUT_MS || 600000);
const holdMs = Number(process.env.SMOKE_HOLD_MS || 45000);
const bundled = fs.readdirSync(path.join(__dirname, '..', 'bundled')).filter((f) => f.endsWith('.jar')).map((f) => path.join(__dirname, '..', 'bundled', f));

(async () => {
  const started = Date.now();
  let lastPhase = '';
  const installer = new Installer(root, {
    onProgress: (p) => {
      if (p.phase !== lastPhase) {
        lastPhase = p.phase;
        console.log(`[smoke] phase ${p.phase} (${p.total})`);
      }
    },
    log: (l) => console.log(`[installer] ${l}`),
  });
  const gameDir = path.resolve(root, 'game');
  const prepared = await installer.prepare({ gameVersion: '26.4', loaderVersion: '0.20.1', gameDir, bundledJars: bundled });
  console.log(`[smoke] installed in ${((Date.now() - started) / 1000).toFixed(1)} s, java ${prepared.java}, ${prepared.libs.length} libraries`);
  console.log(`[smoke] mods: ${fs.readdirSync(path.join(gameDir, 'mods')).join(', ')}`);

  // Second prepare must be a no-op re-verification (everything cached).
  const again = Date.now();
  await installer.prepare({ gameVersion: '26.4', loaderVersion: '0.20.1', gameDir, bundledJars: bundled });
  console.log(`[smoke] re-verify took ${((Date.now() - again) / 1000).toFixed(1)} s`);

  const account = { type: 'offline', name: 'PhantomCI', uuid: offlineUuid('PhantomCI'), accessToken: '0' };
  const command = buildCommand(prepared, { account, gameDir, memoryMb: 3072, env: installer.env });
  // CI runners have no GPU: let the Vulkan backend accept Mesa's CPU renderer (lavapipe).
  command.jvm.unshift('-Drenderpearl.vulkan.allowcpudevice=true');
  let coreStarted = false;
  const child = launch(prepared.java, command, {
    cwd: gameDir,
    onLine: (line) => {
      console.log(line);

      if (!coreStarted && line.includes('PHANTOM core started')) {
        coreStarted = true;
        console.log(`[smoke] PHANTOM core started after ${((Date.now() - started) / 1000).toFixed(1)} s, holding ${holdMs / 1000} s`);
        setTimeout(() => {
          fs.writeFileSync(path.join(root, 'ready'), 'ok');
          setTimeout(() => child.kill(), 15000);
        }, holdMs);
      }
    },
  });
  const timer = setTimeout(() => {
    console.log('[smoke] timeout');
    child.kill();
  }, timeoutMs);
  child.on('exit', (code) => {
    clearTimeout(timer);
    console.log(`[smoke] game exited with ${code}; core started: ${coreStarted}`);
    process.exit(coreStarted ? 0 : 1);
  });
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
