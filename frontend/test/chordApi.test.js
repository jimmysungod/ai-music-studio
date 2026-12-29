import assert from 'node:assert/strict'
import { test } from 'node:test'
import { describeChord, generateChords, readProgression, tonics } from '../src/api/chordApi.js'

const request = {
  key: { tonic: 'C', mode: 'MAJOR' },
  meter: { numerator: 4, denominator: 4 },
  measureCount: 2
}
const chord = { root: 'C', quality: 'MAJOR', bass: 'C', units: 4 }
function sample() {
  return {
    model: 'test', schemaVersion: '1.0.0',
    progression: { measures: [
      { chords: [{ ...chord }] },
      { chords: [{ ...chord, root: 'D', bass: 'F#', units: 2 }, { ...chord, units: 2 }] }
    ] },
    warnings: [{ code: 'OUT_OF_KEY', path: '/measures/1/chords/0' }]
  }
}

test('supports 21 spellings, both qualities, inversions and enharmonic bass', () => {
  assert.equal(new Set(tonics).size, 21)
  for (const name of tonics) {
    assert.equal(describeChord({ ...chord, root: name, bass: name }).symbol, name)
  }
  assert.deepEqual(describeChord({ ...chord, root: 'A', quality: 'MINOR' }),
    { symbol: 'Am/C', position: '第一轉位', units: 4 })
  assert.equal(describeChord({ ...chord, root: 'Db', bass: 'C#' }).position, '原位')
  assert.equal(describeChord({ ...chord, root: 'F#', bass: 'C#' }).position, '第二轉位')
  assert.equal(describeChord({ ...chord, bass: 'D' }), null)
})

test('posts typed input, preserves measure order and marks only the specified chord', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(sample()))
  const { signal } = new AbortController()
  const draft = await generateChords(request, signal)
  const [url, options] = fetch.mock.calls[0].arguments
  assert.equal(url, '/api/chords/generate')
  assert.equal(options.method, 'POST')
  assert.equal(options.headers['Content-Type'], 'application/json')
  assert.deepEqual(JSON.parse(options.body), request)
  assert.equal(options.signal, signal)
  assert.deepEqual(draft.measures.flat().map(c => c.symbol), ['C', 'D/F#', 'C'])
  assert.deepEqual(draft.measures.flat().filter(c => c.outOfKey).map(c => c.symbol), ['D/F#'])
})

test('rejects malformed results before draft replacement', () => {
  for (const mutate of [
    s => { s.model = '' }, s => { s.schemaVersion = '2' }, s => { s.warnings = null },
    s => { s.warnings[0].path = '/measures/2/chords/0' }, s => { s.warnings.push(s.warnings[0]) },
    s => { s.progression.measures.pop() }, s => { s.progression.measures[0].chords = [] },
    s => { s.progression.measures[0].chords[0] = null },
    ...[{ units: 3 }, { units: '4' }, { units: 0 }, { quality: '7' }, { bass: 'H' }, { root: 'C##' }]
      .map(change => s => Object.assign(s.progression.measures[0].chords[0], change))
  ]) {
    const data = sample()
    mutate(data)
    assert.throws(() => readProgression(data, request), /結果格式/)
  }
})

test('maps HTTP and network failures to safe feedback', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => { throw new Error('private') })
  await assert.rejects(generateChords(request), /連線中斷/)
  for (const [status, message] of [[400, /請檢查/], [502, /模型/], [504, /逾時/], [500, /無法/], [200, /結果格式/]]) {
    fetch.mock.mockImplementation(async () => new Response('private', { status }))
    await assert.rejects(generateChords(request), message)
  }
  fetch.mock.mockImplementation(async () => Response.json({
    code: 'MEASURE_UNDERFULL', path: '/measures/1/chords', expected: 4, actual: 3
  }, { status: 502 }))
  await assert.rejects(generateChords(request), /第 2 小節.*預期 4.*實際 3/)
})
