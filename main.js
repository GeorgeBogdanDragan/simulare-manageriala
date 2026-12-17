const { app, BrowserWindow, Menu, shell } = require("electron");
const path = require("path");
if (!app.requestSingleInstanceLock()) app.quit();
let win;
function create() {
  win = new BrowserWindow({
    width: 1360, height: 900, minWidth: 900, minHeight: 600,
    title: "Simulare Manageriala", backgroundColor: "#f3f5f8",
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  Menu.setApplicationMenu(Menu.buildFromTemplate([
    { label: "Fișier", submenu: [{ role: "reload", label: "Reîncarcă" }, { type: "separator" }, { role: "quit", label: "Ieșire" }] },
    { label: "Vizualizare", submenu: [{ role: "zoomIn", label: "Mărește" }, { role: "zoomOut", label: "Micșorează" }, { role: "resetZoom", label: "Dimensiune normală" }, { type: "separator" }, { role: "togglefullscreen", label: "Ecran complet" }] }
  ]));
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: "deny" }; });
  win.loadFile(path.join(__dirname, "app", "index.html"));
}
app.on("second-instance", () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });
app.whenReady().then(create);
app.on("window-all-closed", () => app.quit());
