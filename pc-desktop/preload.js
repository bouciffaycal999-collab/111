const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("casaceramDesktop", {
  isDesktop: true,
  getInfo: () => ipcRenderer.invoke("desktop:getInfo"),
  getNetworkInfo: () => ipcRenderer.invoke("desktop:getNetworkInfo"),
  toggleFullscreen: () => ipcRenderer.invoke("desktop:toggleFullscreen"),
  loadDatabase: () => ipcRenderer.invoke("desktop:loadDb"),
  saveDatabase: (snapshot) => ipcRenderer.invoke("desktop:saveDb", snapshot),
  saveInvoiceTemplate: (tpl) => ipcRenderer.invoke("desktop:saveInvoiceTemplate", tpl),
  loadInvoiceTemplate: () => ipcRenderer.invoke("desktop:loadInvoiceTemplate"),
  createManualBackup: () => ipcRenderer.invoke("desktop:createManualBackup"),
  exportBackup: (snapshot) => ipcRenderer.invoke("desktop:exportBackup", snapshot),
  importBackup: () => ipcRenderer.invoke("desktop:importBackup"),
  openDataFolder: () => ipcRenderer.invoke("desktop:openDataFolder"),
  openInvoicesFolder: () => ipcRenderer.invoke("desktop:openInvoicesFolder"),
  openBackupsFolder: () => ipcRenderer.invoke("desktop:openBackupsFolder"),
  printPage: (options) => ipcRenderer.invoke("desktop:printPage", options),
  printHtml: (html, options) => ipcRenderer.invoke("desktop:printHtml", html, options),
  saveHtmlPdf: (html, suggestedName, options) => ipcRenderer.invoke("desktop:saveHtmlPdf", html, suggestedName, options),
  savePdf: (suggestedName, options) => ipcRenderer.invoke("desktop:savePdf", suggestedName, options),
});
