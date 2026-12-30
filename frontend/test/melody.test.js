import { test } from 'node:test'
import assert from 'node:assert/strict'
import { effectScope, shallowRef } from 'vue'
import { readProgression } from '../src/api/chordApi.js'
import { validRange, midiName, readMelody, generateMelody } from '../src/api/melodyApi.js'
import { useMelody } from '../src/composables/useMelody.js'

const meta = { schemaVersion: '1.0.0', model: 'fixture' }
const note = { type: 'NOTE', pitchClass: 'D', octave: 4, steps: 12 }
function fixture() {
  const context = { key: { tonic: 'C', mode: 'MAJOR' }, meter: { numerator: 4, denominator: 4 }, measureCount: 1 }
  const chord = { root: 'C', bass: 'E', quality: 'MAJOR', units: 4 }
  const progression = { measures: [{ chords: [chord] }] }
  const draft = readProgression({ ...meta, progression, warnings: [] }, context)
  const request = { context, progression, range: { lowMidi: 60, highMidi: 72 } }
  const body = {
    ...meta, melody: { measures: [{ events: [{ ...note }, { type: 'REST', steps: 4 }] }] },
    warnings: [{ code: 'ACCENT_NON_CHORD', path: '/measures/0/events/0', chordPath: '/progression/measures/0/chords/0' }]
  }
  return { draft, request, body }
}

function setup(t) {
  const scope = effectScope()
  const { draft, request, body } = fixture()
  const source = shallowRef(draft)
  const state = scope.run(() => useMelody(() => source.value))
  t.after(() => scope.stop())
  const calls = []
  t.mock.method(globalThis, 'fetch', (url, options) => new Promise((resolve, reject) => {
    calls.push({ url, options, resolve, reject })
  }))
  return { state, source, request, body, calls, scope }
}

test('keeps an independent chord snapshot and displays notes, rests and warning positions', async t => {
  const { state, calls, request, body } = setup(t)
  const original = structuredClone(request)
  request.context.key.tonic = 'D'
  request.progression.measures[0].chords[0].bass = 'C'
  const pending = state.generate()
  await state.generate()
  assert.equal(calls.length, 1)
  assert.equal(calls[0].url, '/api/melodies/generate')
  assert.equal(calls[0].options.method, 'POST')
  assert.deepEqual(JSON.parse(calls[0].options.body), original)
  calls[0].resolve(Response.json(body))
  await pending
  const events = state.result.value.measures[0]
  assert.deepEqual(events.map(e => e.label), ['D4', '休止'])
  assert.deepEqual(events[0].warnings, ['強拍非和弦音 · 和弦 1'])
  assert.equal(events[1].steps, 4)
})

test('preserves the request sent and the original event data independently of edits', async t => {
  const { request, body } = fixture()
  const expected = structuredClone({ request, melody: body.melody })
  t.mock.method(globalThis, 'fetch', async () => Response.json(body))
  const pending = generateMelody(request, new AbortController().signal)
  request.range.lowMidi = 70
  const result = await pending
  assert.deepEqual(result.snapshot, expected)
  const copy = readMelody(body, expected.request)
  body.melody.measures[0].events[0].steps = 1
  copy.measures[0][0].label = 'edited'
  assert.deepEqual(copy.snapshot, expected)
})

test('allows equal MIDI endpoints and blocks invalid ranges before fetch', async t => {
  const { state, calls } = setup(t)
  assert.equal(midiName(0), 'C-1')
  assert.equal(midiName(127), 'G9')
  assert.ok(validRange(60, 60))
  for (const [a, b] of [[-1, 72], [0, 128], [72, 60], ['', 72], [60.1, 72]]) {
    state.low.value = a
    state.high.value = b
    await state.generate()
  }
  assert.equal(calls.length, 0)
})

test('rejects malformed melodies and detached warnings before rendering', () => {
  for (const change of [
    b => { b.melody.measures = [] },
    b => { b.melody.measures[0].events[0].steps = 10 },
    b => { b.melody.measures[0].events[0].octave = 6 },
    b => { b.melody.measures[0].events[1].pitchClass = 'A' },
    b => { b.melody.measures[0].events = [{ type: 'REST', steps: 16 }] },
    b => { b.warnings[0].path = '/measures/0/events/1' },
    b => { b.warnings[0].chordPath = '/progression/measures/0/chords/2' },
    b => { b.warnings[0].code = 'UNKNOWN' }
  ]) {
    const { body, request } = fixture()
    change(body)
    assert.throws(() => readMelody(body, request), /旋律資料/)
  }
})

test('replacement draft aborts pending work and ignores late success and failure', async t => {
  const { state, source, calls, body } = setup(t)
  const old = state.generate()
  source.value = fixture().draft
  assert.ok(calls[0].options.signal.aborted)
  const next = state.generate()
  calls[0].resolve(Response.json(body))
  await old
  assert.equal(state.result.value, null)
  assert.ok(state.pending.value)
  state.low.value = 61
  assert.ok(calls[1].options.signal.aborted)
  calls[1].reject(new Error('late'))
  await next
  assert.equal(state.error.value, '')
  const current = state.generate()
  calls[2].resolve(Response.json(body))
  await current
  assert.equal(state.result.value.range.lowMidi, 61)
  source.value = fixture().draft
  assert.equal(state.result.value, null)
})

test('keeps the previous result on cancellation, timeout and invalid responses', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] })
  const { state, calls, body, scope } = setup(t)
  const first = state.generate()
  calls[0].resolve(Response.json(body))
  await first
  const previous = state.result.value
  state.high.value = 80
  for (const action of ['cancel', 'timeout', 'invalid', 'dispose']) {
    const pending = state.generate()
    const call = calls.at(-1)
    if (action === 'cancel') state.cancel()
    if (action === 'timeout') t.mock.timers.tick(200_000)
    if (action === 'dispose') scope.stop()
    if (action !== 'invalid') assert.ok(call.options.signal.aborted)
    call.resolve(new Response('invalid'))
    await pending
    if (action === 'timeout') assert.match(state.error.value, /逾時/)
    if (action === 'invalid') assert.match(state.error.value, /旋律資料/)
    assert.equal(state.result.value, previous)
    assert.equal(previous.range.highMidi, 72)
  }
})

test('maps HTTP failures without exposing upstream details', async t => {
  const { request } = fixture()
  const signal = new AbortController().signal
  let response
  t.mock.method(globalThis, 'fetch', async () => response)
  for (const [status, code, message] of [[400, '', /音域/], [502, 'TRUNCATED', /截斷/],
    [502, 'PITCH_OUT_OF_RANGE', /第 1 小節第 2 個事件/], [504, '', /逾時/]]) {
    response = Response.json({ code, path: '/measures/0/events/1', details: 'private' }, { status })
    await assert.rejects(generateMelody(request, signal), message)
  }
})
