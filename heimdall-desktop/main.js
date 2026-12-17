'use strict'
// Heimdall Desktop: starts heimdall-standalone on a bundled Java runtime, on localhost with a
// token of its own, signs this window in with it and shows the dashboard. The dashboard starts
// on the list of local JVMs; one running Heimdall itself offers its full dashboard.
const { app, BrowserWindow, dialog, shell } = require('electron')
const { spawn } = require('node:child_process')
const path = require('node:path')
const { freePort, newToken, javaPath, standaloneArgs, waitFor, isLocalDashboard } = require('./lib')

let child = null

async function start() {
  const resources = app.isPackaged ? process.resourcesPath : path.join(__dirname, 'build', 'resources', '..')
  const jar = path.join(resources, 'heimdall', 'heimdall-standalone.jar')
  const port = await freePort()
  const token = newToken()
  child = spawn(javaPath(resources), standaloneArgs(jar, port, token), { stdio: 'ignore', windowsHide: true })
  child.on('exit', code => {
    if (!app.isQuitting) {
      dialog.showErrorBox('Heimdall stopped', `The Heimdall process ended (code ${code}).`)
      app.quit()
    }
  })

  const base = `http://127.0.0.1:${port}/heimdall/`
  if (!(await waitFor(`${base}api/auth/status`))) {
    dialog.showErrorBox('Heimdall did not start', 'The Heimdall process did not answer within a minute.')
    app.quit()
    return
  }

  const win = new BrowserWindow({ width: 1400, height: 900, title: 'Heimdall', webPreferences: { sandbox: true, contextIsolation: true } })
  // sign in: the session cookie lands in this window's session
  await win.webContents.session.fetch(`${base}api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ token }),
  })
  win.webContents.setWindowOpenHandler(({ url }) => {
    // another JVM's own Heimdall opens in a window of its own; anything else in the browser
    if (isLocalDashboard(url)) return { action: 'allow' }
    shell.openExternal(url)
    return { action: 'deny' }
  })
  win.webContents.on('will-navigate', (event, url) => {
    if (!isLocalDashboard(url)) {
      event.preventDefault()
      shell.openExternal(url)
    }
  })
  await win.loadURL(`${base}#/jvms`)
}

app.whenReady().then(start)
app.on('before-quit', () => {
  app.isQuitting = true
  if (child) child.kill()
})
app.on('window-all-closed', () => app.quit())
