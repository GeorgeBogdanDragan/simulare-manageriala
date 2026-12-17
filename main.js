const { app, BrowserWindow, Menu, shell, dialog } = require("electron");
const path = require("path");
const { autoUpdater } = require("electron-updater");
if (!app.requestSingleInstanceLock()) app.quit();
let win;
function create() {
  win = new BrowserWindow({
    width: 1360, height: 900, minWidth: 900, minHeight: 600,
    title: "Simulare Manageriala", backgroundColor: "#f3f5f8",
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  Menu.setApplicationMenu(Menu.buildFromTemplate([
    { label: "Fișier", submenu: [{ role: "reload", label: "Reîncarcă" }, { label: "Verifică actualizări", click: () => checkUpdates(true) }, { type: "separator" }, { role: "quit", label: "Ieșire" }] },
    { label: "Vizualizare", submenu: [{ role: "zoomIn", label: "Mărește" }, { role: "zoomOut", label: "Micșorează" }, { role: "resetZoom", label: "Dimensiune normală" }, { type: "separator" }, { role: "togglefullscreen", label: "Ecran complet" }] }
  ]));
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: "deny" }; });
  win.loadFile(path.join(__dirname, "app", "index.html"));
}

// ---------- actualizări automate (GitHub Releases) ----------
let manual = false, asked = false;
autoUpdater.autoDownload = true;
autoUpdater.autoInstallOnAppQuit = true;
function checkUpdates(m) {
  if (!app.isPackaged) return;
  manual = !!m;
  autoUpdater.checkForUpdates().catch(() => {
    if (manual) dialog.showMessageBox(win, { type: "warning", title: "Actualizări", message: "Nu am putut verifica actualizările.", detail: "Verificați conexiunea la internet." });
  });
}
autoUpdater.on("update-not-available", () => {
  if (manual) dialog.showMessageBox(win, { type: "info", title: "Actualizări", message: `Aveți ultima versiune (${app.getVersion()}).` });
});
autoUpdater.on("update-downloaded", (info) => {
  if (asked) return; asked = true;
  dialog.showMessageBox(win, {
    type: "info", buttons: ["Repornește acum", "La închiderea aplicației"], defaultId: 0, cancelId: 1,
    title: "Actualizare disponibilă", message: `Versiunea ${info.version} a fost descărcată.`,
    detail: "Datele rămân pe calculator și în cloud. Dacă alegeți „La închiderea aplicației”, actualizarea se instalează data viitoare când închideți programul."
  }).then(r => { if (r.response === 0) autoUpdater.quitAndInstall(); });
});

app.on("second-instance", () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });
app.whenReady().then(() => {
  create();
  setTimeout(() => checkUpdates(false), 5000);
  setInterval(() => checkUpdates(false), 4 * 3600 * 1000);
});
app.on("window-all-closed", () => app.quit());
