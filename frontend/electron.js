const { app, BrowserWindow } = require('electron');
const path = require('path');
const { spawn } = require('child_process');
const fs = require('fs');

let mainWindow;
let backendProcess;

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1200,
    height: 800,
    webPreferences: {
      nodeIntegration: true,
      contextIsolation: false
    }
  });

  const isDev = true;
  if (isDev) {
    mainWindow.loadURL('http://localhost:5173');
    mainWindow.webContents.openDevTools();
  } else {
    mainWindow.loadFile(path.join(__dirname, 'dist', 'index.html'));
  }
}

function startBackend() {
  // In a real production packaged app, the jar would be bundled into a specific resources folder
  const isDev = true;
  const jarPath = isDev 
      ? path.join(__dirname, '..', 'backend', 'build', 'libs', 'secureclaw-runtime-0.0.1-SNAPSHOT.jar')
      : path.join(process.resourcesPath, 'secureclaw-runtime.jar');

  if (fs.existsSync(jarPath)) {
    console.log(`Starting backend from: ${jarPath}`);
    backendProcess = spawn('java', ['-jar', jarPath]);
    
    backendProcess.stdout.on('data', (data) => console.log(`[Backend]: ${data}`));
    backendProcess.stderr.on('data', (data) => console.error(`[Backend Err]: ${data}`));
  } else {
    console.error(`Could not find backend JAR at ${jarPath}`);
  }
}

app.whenReady().then(() => {
  startBackend();
  createWindow();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});

app.on('before-quit', () => {
  if (backendProcess) {
    console.log('Killing backend process...');
    backendProcess.kill();
  }
});
