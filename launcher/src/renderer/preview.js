'use strict';

// Design preview outside Electron (opened as a plain page): a fake launcher API with sample data.
// Never active in the real app, where the preload script provides window.phantom.
if (!window.phantom) {
  const q = new URLSearchParams(location.search);
  const listeners = {};
  const emit = (ch, d) => (listeners[ch] || []).forEach((f) => f(d));
  const sample = {
    selected: 'ms:1',
    offlineAllowed: q.get('locked') !== '1',
    accounts: q.get('empty') === '1' ? [] : [
      { id: 'ms:1', type: 'microsoft', name: 'Meln', uuid: '069a79f444e94726a5befca90e38aaf5' },
      { id: 'offline:herobrine', type: 'offline', name: 'Herobrine', uuid: 'f84c6a790a4e3e0b8b0b5b1b8e9a0f5c' },
    ],
  };
  if (q.get('empty') === '1') sample.selected = null;
  const on = (ch) => (f) => ((listeners[ch] = listeners[ch] || []).push(f), () => {});
  window.phantom = {
    info: async () => ({ launcher: '0.1.0', game: '26.4', loader: '0.20.1', mods: ['phantom-client-0.5.4-beta'], dataDir: 'C:\\Users\\Meln\\AppData\\Roaming\\.phantom' }),
    accounts: async () => sample,
    selectAccount: async (id) => ((sample.selected = id), sample),
    removeAccount: async () => sample,
    addOffline: async (n) => ({ ok: false, error: 'Prévia: nada é salvo.' }),
    startMicrosoft: async () => (setTimeout(() => emit('auth:status', { state: 'code', userCode: 'PH4N-T0M7', url: 'https://www.microsoft.com/link' }), 300), { ok: true }),
    cancelMicrosoft: async () => {},
    settings: async () => ({ memoryMb: 6144, javaPath: '', closeOnLaunch: false, clientId: '' }),
    saveSettings: async (s) => s,
    play: async () => ({ ok: true }),
    openGameFolder: async () => {},
    openExternal: async () => {},
    copy: async () => {},
    minimize: async () => {},
    close: async () => {},
    onAuth: on('auth:status'),
    onProgress: on('game:progress'),
    onLog: on('game:log'),
    onState: on('game:state'),
  };
  window.__preview = { emit, query: q };
}
