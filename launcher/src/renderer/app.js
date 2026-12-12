'use strict';

const api = window.phantom;
const $ = (id) => document.getElementById(id);
const STEPS = [
  ['metadata', 'Versões'], ['java', 'Java'], ['libraries', 'Bibliotecas'], ['assets', 'Recursos'],
  ['mods', 'Mods'], ['auth', 'Conta'], ['launch', 'Iniciando'],
];
let state = { accounts: { accounts: [], selected: null, offlineAllowed: false }, game: 'idle' };

function toast(text, kind = '') {
  const el = document.createElement('div');
  el.className = `toast ${kind}`;
  el.textContent = text;
  $('toasts').appendChild(el);
  setTimeout(() => {
    el.classList.add('out');
    setTimeout(() => el.remove(), 400);
  }, 4200);
}

function initials(name) {
  return (name || '?').slice(0, 1).toUpperCase();
}

// ---------- navigation ----------
function showView(name) {
  document.querySelectorAll('.rail-btn[data-view]').forEach((b) => b.classList.toggle('active', b.dataset.view === name));
  document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === `view-${name}`));
  const active = document.querySelector(`.rail-btn[data-view="${name}"]`);
  document.querySelector('.rail-indicator').style.top = `${active.offsetTop}px`;
}

document.querySelectorAll('.rail-btn[data-view]').forEach((b) => b.addEventListener('click', () => showView(b.dataset.view)));
$('btn-min').onclick = () => api.minimize();
$('btn-close').onclick = () => api.close();
$('btn-console').onclick = () => $('console').classList.toggle('open');
$('btn-console-close').onclick = () => $('console').classList.remove('open');

// ---------- accounts ----------
function renderAccounts() {
  const { accounts, selected, offlineAllowed } = state.accounts;
  const current = accounts.find((a) => a.id === selected) || accounts[0];
  $('chip-avatar').textContent = current ? initials(current.name) : '?';
  $('chip-avatar').classList.toggle('offline', current?.type === 'offline');
  $('chip-name').textContent = current ? current.name : 'Sem conta';
  $('chip-type').textContent = current ? (current.type === 'microsoft' ? 'Conta Microsoft' : 'Perfil offline') : 'Adicione uma conta';
  $('offline-card').classList.toggle('locked', !offlineAllowed);

  const menu = $('account-menu');
  menu.innerHTML = '';

  for (const a of accounts) {
    const item = document.createElement('button');
    item.innerHTML = `<span class="avatar ${a.type === 'offline' ? 'offline' : ''}"></span><span class="chip-text"><b></b><small>${a.type === 'microsoft' ? 'Microsoft' : 'Offline'}</small></span>`;
    item.querySelector('.avatar').textContent = initials(a.name);
    item.querySelector('b').textContent = a.name;
    item.onclick = async () => {
      state.accounts = await api.selectAccount(a.id);
      menu.classList.remove('open');
      renderAccounts();
    };
    menu.appendChild(item);
  }

  const add = document.createElement('button');
  add.className = 'menu-add';
  add.textContent = '+ Gerenciar contas';
  add.onclick = () => {
    menu.classList.remove('open');
    showView('accounts');
  };
  menu.appendChild(add);

  const list = $('account-list');
  list.innerHTML = accounts.length ? '' : '<div class="empty">Nenhuma conta ainda.</div>';

  accounts.forEach((a, i) => {
    const row = document.createElement('div');
    row.className = `acc ${a.id === (current && current.id) ? 'selected' : ''}`;
    row.style.animationDelay = `${i * 50}ms`;
    row.innerHTML = `<span class="avatar ${a.type === 'offline' ? 'offline' : ''}"></span><div class="meta"><b></b><small></small></div><span class="badge ${a.type === 'offline' ? 'offline' : ''}">${a.type === 'microsoft' ? 'Microsoft' : 'Offline'}</span><div class="actions"><button class="btn ghost small use">Usar</button><button class="btn ghost small rm">Remover</button></div>`;
    row.querySelector('.avatar').textContent = initials(a.name);
    row.querySelector('b').textContent = a.name;
    row.querySelector('small').textContent = a.uuid ? a.uuid.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5') : '';
    row.querySelector('.use').onclick = async () => {
      state.accounts = await api.selectAccount(a.id);
      renderAccounts();
    };
    row.querySelector('.rm').onclick = async () => {
      state.accounts = await api.removeAccount(a.id);
      renderAccounts();
      toast(`Conta ${a.name} removida.`);
    };
    list.appendChild(row);
  });
}

$('account-chip').onclick = (e) => {
  e.stopPropagation();
  $('account-menu').classList.toggle('open');
};
document.addEventListener('click', () => $('account-menu').classList.remove('open'));

$('btn-add-offline').onclick = async () => {
  const name = $('offline-name').value.trim();
  const res = await api.addOffline(name);

  if (res.ok) {
    state.accounts = res.accounts;
    $('offline-name').value = '';
    $('offline-hint').textContent = 'Para servidores offline e LAN.';
    $('offline-hint').classList.remove('bad');
    renderAccounts();
    toast(`Perfil offline ${name} pronto.`, 'good');
  } else {
    $('offline-hint').textContent = res.error;
    $('offline-hint').classList.add('bad');
  }
};
$('offline-name').addEventListener('keydown', (e) => e.key === 'Enter' && $('btn-add-offline').click());

// ---------- Microsoft sign-in ----------
function modal(open) {
  $('modal-ms').classList.toggle('open', open);
}

$('btn-add-ms').onclick = async () => {
  $('ms-title').textContent = 'Entrar com Microsoft';
  $('ms-text').textContent = 'Gerando código…';
  $('ms-code').textContent = '········';
  $('ms-spinner').classList.remove('ok');
  modal(true);
  const res = await api.startMicrosoft();

  if (!res.ok) {
    modal(false);
    toast(res.error, 'bad');

    if (/Client ID/.test(res.error)) {
      showView('settings');
    }
  }
};
let msUrl = 'https://www.microsoft.com/link';
$('btn-ms-open').onclick = () => api.openExternal(msUrl);
$('btn-ms-copy').onclick = () => {
  api.copy($('ms-code').textContent);
  toast('Código copiado.');
};
$('btn-ms-cancel').onclick = () => {
  api.cancelMicrosoft();
  modal(false);
};

api.onAuth((s) => {
  if (s.state === 'code') {
    msUrl = s.url;
    $('ms-code').textContent = s.userCode;
    $('ms-text').textContent = 'Abra a página da Microsoft e digite este código:';
  } else if (s.state === 'verifying') {
    $('ms-title').textContent = 'Verificando a conta…';
    $('ms-text').textContent = 'Conferindo Xbox Live e a posse do Minecraft.';
  } else if (s.state === 'done') {
    $('ms-spinner').classList.add('ok');
    $('ms-title').textContent = `Bem-vindo, ${s.name}!`;
    $('ms-text').textContent = 'Conta adicionada.';
    state.accounts = s.accounts;
    renderAccounts();
    setTimeout(() => modal(false), 1300);
  } else if (s.state === 'error') {
    modal(false);
    toast(s.error, 'bad');
  }
});

// ---------- play ----------
function renderSteps(activePhase, finished) {
  const index = STEPS.findIndex(([p]) => p === activePhase);
  $('steps').innerHTML = STEPS.map(([p, label], i) => `<span class="step ${finished || i < index ? 'done' : i === index ? 'active' : ''}"><i></i>${label}</span>`).join('');
}

function setGame(stateName, detail) {
  state.game = stateName;
  const btn = $('btn-play');
  btn.classList.toggle('busy', stateName === 'installing');
  btn.classList.toggle('running', stateName === 'running');
  btn.disabled = stateName !== 'idle' && stateName !== 'stopped' && stateName !== 'error';
  $('play-label').textContent = stateName === 'installing' ? 'PREPARANDO' : stateName === 'running' ? 'EM JOGO' : 'JOGAR';

  if (stateName === 'running') {
    renderSteps(null, true);
    $('progress-fill').style.width = '100%';
    $('progress-label').textContent = 'Minecraft aberto. Bom jogo!';
  } else if (stateName === 'stopped' || stateName === 'idle') {
    $('progress-label').textContent = stateName === 'stopped' ? 'O jogo foi fechado.' : 'Pronto para jogar';
  } else if (stateName === 'error') {
    $('progress-label').textContent = detail || 'Algo deu errado.';
    toast(detail || 'Algo deu errado.', 'bad');
  }
}

$('btn-play').onclick = async () => {
  if (!state.accounts.accounts.length) {
    showView('accounts');
    toast('Adicione uma conta para jogar.');
    return;
  }

  setGame('installing');
  renderSteps('metadata');
  const res = await api.play();

  if (!res.ok && state.game !== 'error') {
    setGame('error', res.error);
  }
};

api.onProgress((p) => {
  renderSteps(p.phase);
  const label = STEPS.find(([k]) => k === p.phase)?.[1] || p.phase;
  const pct = p.total ? Math.round((100 * p.done) / p.total) : 0;
  const order = STEPS.findIndex(([k]) => k === p.phase);
  const overall = ((order + pct / 100) / STEPS.length) * 100;
  $('progress-fill').style.width = `${Math.max(3, overall)}%`;
  $('progress-label').textContent = p.total > 1 ? `${label}: ${p.done.toLocaleString('pt-BR')} de ${p.total.toLocaleString('pt-BR')}` : `${label}…`;
});
api.onState((s) => setGame(s.state, s.error));

const log = $('console-log');
api.onLog((line) => {
  log.textContent += `${line}\n`;

  if (log.textContent.length > 200000) {
    log.textContent = log.textContent.slice(-150000);
  }

  log.scrollTop = log.scrollHeight;
});

// ---------- settings ----------
async function loadSettings() {
  const s = await api.settings();
  const mem = $('set-memory');
  mem.value = s.memoryMb;
  const paint = () => {
    $('set-memory-value').textContent = `${(mem.value / 1024).toFixed(1).replace('.0', '')} GB`;
    mem.style.setProperty('--fill', `${((mem.value - mem.min) / (mem.max - mem.min)) * 100}%`);
  };
  paint();
  mem.oninput = paint;
  mem.onchange = () => api.saveSettings({ memoryMb: Number(mem.value) });
  $('set-java').value = s.javaPath;
  $('set-java').onchange = () => api.saveSettings({ javaPath: $('set-java').value.trim() });
  $('set-close').checked = s.closeOnLaunch;
  $('set-close').onchange = () => api.saveSettings({ closeOnLaunch: $('set-close').checked });
  $('set-client').value = s.clientId;
  $('set-client').onchange = () => {
    api.saveSettings({ clientId: $('set-client').value.trim() });
    toast('Client ID salvo.');
  };
}

$('link-appreg').onclick = (e) => {
  e.preventDefault();
  api.openExternal('https://aka.ms/AppRegInfo');
};
$('btn-folder').onclick = () => api.openGameFolder();

(async function init() {
  const info = await api.info();
  const phantom = info.mods.find((m) => m.startsWith('phantom-client')) || 'phantom-client';
  $('version-pills').innerHTML = `<span class="pill"><i></i>Minecraft ${info.game}</span><span class="pill"><i></i>Fabric ${info.loader}</span><span class="pill"><i></i>PHANTOM ${phantom.replace('phantom-client-', '')}</span>`;
  $('data-dir').textContent = info.dataDir;
  state.accounts = await api.accounts();
  renderAccounts();
  renderSteps(null);
  await loadSettings();
  requestAnimationFrame(() => showView('home'));
})();
