'use strict';

const { contextBridge, ipcRenderer } = require('electron');

// The only bridge between the interface and the launcher: no Node access in the page.
const on = (channel) => (callback) => {
  const listener = (_event, data) => callback(data);
  ipcRenderer.on(channel, listener);
  return () => ipcRenderer.removeListener(channel, listener);
};

contextBridge.exposeInMainWorld('phantom', {
  info: () => ipcRenderer.invoke('app:info'),
  accounts: () => ipcRenderer.invoke('accounts:list'),
  selectAccount: (id) => ipcRenderer.invoke('accounts:select', id),
  removeAccount: (id) => ipcRenderer.invoke('accounts:remove', id),
  addOffline: (name) => ipcRenderer.invoke('accounts:addOffline', name),
  startMicrosoft: () => ipcRenderer.invoke('auth:start'),
  cancelMicrosoft: () => ipcRenderer.invoke('auth:cancel'),
  settings: () => ipcRenderer.invoke('settings:get'),
  saveSettings: (s) => ipcRenderer.invoke('settings:set', s),
  play: () => ipcRenderer.invoke('game:play'),
  openGameFolder: () => ipcRenderer.invoke('game:openFolder'),
  openExternal: (url) => ipcRenderer.invoke('shell:open', url),
  copy: (text) => ipcRenderer.invoke('clipboard:write', text),
  minimize: () => ipcRenderer.invoke('window:minimize'),
  close: () => ipcRenderer.invoke('window:close'),
  onAuth: on('auth:status'),
  onProgress: on('game:progress'),
  onLog: on('game:log'),
  onState: on('game:state'),
});
