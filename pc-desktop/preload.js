const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("casaceramDesktop", {
  isDesktop: true,
  getInfo: () => ipcRenderer.invoke("desktop:getInfo"),
  getNetworkInfo: () => ipcRenderer.invoke("desktop:getNetworkInfo"),
  toggleFullscreen: () => ipcRenderer.invoke("desktop:toggleFullscreen"),
  loadDatabase: () => ipcRenderer.invoke("desktop:loadDb"),
  saveDatabase: (snapshot) => ipcRenderer.invoke("desktop:saveDb", snapshot),
  exportBackup: (snapshot) => ipcRenderer.invoke("desktop:exportBackup", snapshot),
  importBackup: () => ipcRenderer.invoke("desktop:importBackup"),
  openDataFolder: () => ipcRenderer.invoke("desktop:openDataFolder"),
  printPage: (options) => ipcRenderer.invoke("desktop:printPage", options),
  savePdf: (suggestedName, options) => ipcRenderer.invoke("desktop:savePdf", suggestedName, options),
});
