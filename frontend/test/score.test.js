import { test } from 'node:test'
import assert from 'node:assert/strict'
import { effectScope, shallowRef } from 'vue'
import { fetchScore, readScore, validTempo } from '../src/api/scoreApi.js'
import { useScore } from '../src/composables/useScore.js'

const abc = 'X:1\nT:Untitled\nM:6/8\nL:1/16\nQ:1/4=120\nK:Am\n"Am/C"C6- "D/A"C2 z4 |]\n'
const success = { schemaVersion: '1.0.0', abc }

function setup(t) {
  const scope = effectScope()
  const source = shallowRef({ request: { range: { lowMidi: 60 } }, melody: { measures: [] } })
  const state = scope.run(() => useScore(() => source.value))
  const calls = []
  t.mock.method(globalThis, 'fetch', (url, options) => new Promise((resolve, reject) => {
    calls.push({ url, options, resolve, reject })
  }))
  t.after(() => scope.stop())
  return { scope, source, state, calls }
}

test('accepts only a versioned single M09 score matching the requested tempo', () => {
  assert.equal(readScore(success, 120), abc)
  assert.equal(readScore(success, 121), null)
  for (const body of [null, {}, { ...success, schemaVersion: '2.0.0' }, { ...success, html: '' }]) {
    assert.equal(readScore(body, 120), null)
  }
  for (const value of [null, '', abc + abc, abc.trim(), abc + '\n', abc.replace('z4', '<svg>'),
    abc.replace('6/8', '2/2'), abc.replace('C6-', 'C0'), abc.replace(' |]', ' |')]) {
    assert.equal(readScore({ ...success, abc: value }, 120), null)
  }
})

test('sends only the paired snapshot and integer qpm, and clears a stale score on edits', async t => {
  const { state, source, calls } = setup(t)
  for (const value of ['', 0, 1.5, '120', 2147483648]) {
    state.qpm.value = value
    await state.convert()
  }
  assert.equal(calls.length, 0)
  assert.ok(validTempo(1) && validTempo(2147483647))
  state.qpm.value = 120
  const pending = state.convert()
  await state.convert()
  assert.equal(calls.length, 1)
  assert.equal(calls[0].url, '/api/scores/abc')
  assert.equal(calls[0].options.method, 'POST')
  assert.deepEqual(JSON.parse(calls[0].options.body), { ...source.value, qpm: 120 })
  calls[0].resolve(Response.json(success))
  await pending
  assert.equal(state.score.value.abc, abc)
  const retry = state.convert()
  calls[1].resolve(Response.json({ ...success, schemaVersion: '9' }))
  await retry
  assert.match(state.error.value, /格式/)
  assert.equal(state.score.value.abc, abc)
  state.qpm.value = 90
  assert.equal(state.score.value, null)
})

test('cancellation, replacement, timeout and disposal invalidate late results', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] })
  const { state, source, scope, calls } = setup(t)
  for (const action of ['cancel', 'replace', 'tempo', 'timeout', 'dispose']) {
    const old = state.convert()
    const call = calls.at(-1)
    if (action === 'cancel') state.cancel()
    if (action === 'replace') source.value = { ...source.value }
    if (action === 'tempo') state.qpm.value = 96
    if (action === 'timeout') t.mock.timers.tick(10000)
    if (action === 'dispose') scope.stop()
    assert.ok(call.options.signal.aborted)
    if (action === 'timeout') assert.match(state.error.value, /逾時/)
    call.resolve(Response.json({ ...success, abc: abc.replace('120', state.qpm.value) }))
    await old
    assert.equal(state.score.value, null)
    assert.equal(state.pending.value, false)
  }
})

test('a late error cannot unlock a new conversion', async t => {
  const { state, calls } = setup(t)
  const old = state.convert()
  state.cancel()
  const current = state.convert()
  calls[0].reject(new Error('private'))
  await old
  assert.equal(state.pending.value, true)
  assert.equal(state.error.value, '')
  calls[1].resolve(Response.json(success))
  await current
  assert.equal(state.score.value.abc, abc)
})

test('hides server details and handles malformed responses', async t => {
  let status
  t.mock.method(globalThis, 'fetch', async () => new Response('private', { status }))
  for (const [code, message] of [[400, /速度/], [422, /調號/], [500, /失敗/], [200, /格式/]]) {
    status = code
    await assert.rejects(fetchScore({}, 120), err => message.test(err.message) && !err.message.includes('private'))
  }
})
