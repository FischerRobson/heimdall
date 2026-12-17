'use strict'
const test = require('node:test')
const assert = require('node:assert')
const { freePort, newToken, javaPath, standaloneArgs, waitFor, isLocalDashboard } = require('../lib')

test('freePort gives a usable port', async () => {
  const port = await freePort()
  assert.ok(port > 0 && port < 65536)
})

test('tokens are long and differ', () => {
  const a = newToken()
  assert.strictEqual(a.length, 64)
  assert.notStrictEqual(a, newToken())
})

test('javaPath prefers the bundled runtime', () => {
  assert.match(javaPath('/r', 'linux', () => true), /heimdall[/\\]runtime[/\\]bin[/\\]java$/)
  assert.match(javaPath('C:\\r', 'win32', () => true), /java\.exe$/)
  assert.strictEqual(javaPath('/r', 'linux', () => false), 'java')
})

test('the standalone listens on localhost with the token', () => {
  const args = standaloneArgs('/x.jar', 1234, 'tok')
  assert.ok(args.includes('-Dquarkus.http.port=1234'))
  assert.ok(args.includes('-Dquarkus.http.host=127.0.0.1'))
  assert.ok(args.includes('-Dheimdall.auth.token=tok'))
  assert.deepStrictEqual(args.slice(-2), ['-jar', '/x.jar'])
})

test('waitFor retries until it answers, and gives up', async () => {
  let calls = 0
  const flaky = async () => { if (++calls < 3) throw new Error('refused') }
  assert.strictEqual(await waitFor('u', 1000, flaky, async () => {}), true)
  assert.strictEqual(calls, 3)
  assert.strictEqual(await waitFor('u', -1, async () => { throw new Error('no') }, async () => {}), false)
})

test('only local Heimdall dashboards stay in the app', () => {
  assert.ok(isLocalDashboard('http://localhost:8080/heimdall/'))
  assert.ok(isLocalDashboard('http://127.0.0.1:41234/heimdall/#/jvms'))
  assert.ok(!isLocalDashboard('https://evil.example/heimdall/'))
  assert.ok(!isLocalDashboard('http://localhost:8080/admin'))
  assert.ok(!isLocalDashboard('file:///etc/passwd'))
  assert.ok(!isLocalDashboard('not a url'))
})
