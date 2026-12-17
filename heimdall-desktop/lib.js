'use strict'
// Helpers of the Electron main process, kept free of Electron so they can be tested with node --test.
const crypto = require('node:crypto')
const net = require('node:net')
const path = require('node:path')

/** A free TCP port on localhost. */
function freePort() {
  return new Promise((resolve, reject) => {
    const server = net.createServer()
    server.unref()
    server.on('error', reject)
    server.listen(0, '127.0.0.1', () => {
      const { port } = server.address()
      server.close(() => resolve(port))
    })
  })
}

/** A token for this run only: the standalone listens on localhost, other local processes must not use it. */
function newToken() {
  return crypto.randomBytes(32).toString('hex')
}

/** The bundled runtime's java, or the one on the PATH while developing. */
function javaPath(resourcesDir, platform = process.platform, exists = require('node:fs').existsSync) {
  const exe = platform === 'win32' ? 'java.exe' : 'java'
  const bundled = path.join(resourcesDir, 'heimdall', 'runtime', 'bin', exe)
  return exists(bundled) ? bundled : exe
}

/** The command line of heimdall-standalone, on localhost only, with this run's token. */
function standaloneArgs(jar, port, token) {
  return [
    `-Dquarkus.http.port=${port}`,
    '-Dquarkus.http.host=127.0.0.1',
    `-Dheimdall.auth.token=${token}`,
    // the desktop is the operator: what is off by default in prod is on here
    '-Dheimdall.features.heap-histogram=true',
    '-XX:+UseSerialGC',
    '-Xmx256m',
    '-jar', jar,
  ]
}

/** Polls url until it answers (any HTTP status) or the time is up. */
async function waitFor(url, timeoutMs = 60000, fetchImpl = fetch, sleep = ms => new Promise(r => setTimeout(r, ms))) {
  const until = Date.now() + timeoutMs
  for (;;) {
    try {
      await fetchImpl(url)
      return true
    } catch {
      if (Date.now() > until) return false
      await sleep(250)
    }
  }
}

/** Links the window may follow itself: the standalone's pages and other local Heimdall dashboards. */
function isLocalDashboard(url) {
  try {
    const u = new URL(url)
    return u.protocol === 'http:' && ['localhost', '127.0.0.1', '[::1]'].includes(u.hostname) && u.pathname.startsWith('/heimdall')
  } catch {
    return false
  }
}

module.exports = { freePort, newToken, javaPath, standaloneArgs, waitFor, isLocalDashboard }
