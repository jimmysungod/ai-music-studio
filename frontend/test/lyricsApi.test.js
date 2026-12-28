import assert from 'node:assert/strict'
import { test } from 'node:test'
import { readFileSync } from 'node:fs'
import { generateLyrics, generateStructuredLyrics } from '../src/api/lyricsApi.js'

const song = { model: 'mock', lyrics: 'sample' }

const fixture = new URL('../../backend/src/test/resources/lyrics-v1/en.json', import.meta.url)
const structured = { model: 'mock', schemaVersion: '1.0.0', lyrics: JSON.parse(readFileSync(fixture, 'utf8')) }

test('routes structured requests separately and preserves options and signal', async t => {
  const input = { theme: 'Paper City', language: 'English', genre: 'folk', mood: 'happy',
    temperature: 0, topK: 20, topP: 0.8, seed: 0, numPredict: 512, numCtx: 4096 }
  const { signal } = new AbortController()
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(structured))
  assert.deepEqual(await generateStructuredLyrics(input, signal), structured)
  const [url, options] = fetch.mock.calls[0].arguments
  assert.equal(url, '/api/lyrics/generate/structured')
  assert.equal(options.method, 'POST')
  assert.equal(options.signal, signal)
  assert.deepEqual(JSON.parse(options.body), input)
  await assert.rejects(generateLyrics(input), /生成結果/)
})

test('rejects incompatible structured responses and recovers', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(structured))
  for (const change of [
    r => { r.lyrics = 'plain' },
    r => { r.schemaVersion = '2.0.0' },
    r => { r.generation = { truncated: true } },
    r => { r.generation = { doneReason: 'length' } },
    r => { r.lyrics.title = ' ' },
    r => { r.lyrics.sections.pop() },
    r => { r.lyrics.sections.reverse() },
    r => { r.lyrics.sections[0] = null },
    r => { r.lyrics.sections[0].lines.pop() },
    r => { r.lyrics.sections[0].lines[1] = 'two\nlines' },
    r => { r.lyrics.sections[3].lines[0] = 'different' }
  ]) {
    const response = structuredClone(structured)
    change(response)
    fetch.mock.mockImplementationOnce(async () => Response.json(response))
    await assert.rejects(generateStructuredLyrics({}), /生成結果/)
  }
  assert.deepEqual(await generateStructuredLyrics({}), structured)
})

for (const status of [400, 500, 502, 503, 504]) {
  test('recovers after HTTP ' + status, async t => {
    const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(song))
    fetch.mock.mockImplementationOnce(async () => new Response('internal details', { status }))
    await assert.rejects(generateLyrics({}), error => {
      assert.match(error.message, new RegExp('HTTP ' + status))
      assert.doesNotMatch(error.message, /internal details/)
      return true
    })
    assert.deepEqual(await generateLyrics({}), song)
  })
}

test('recovers from connection failure and interrupted body transfer', async t => {
  const fetch = t.mock.method(globalThis, 'fetch', async () => Response.json(song))
  const offline = async () => { throw new TypeError('offline') }
  for (const failure of [offline, async () => ({ ok: true, text: offline })]) {
    fetch.mock.mockImplementationOnce(failure)
    await assert.rejects(generateLyrics({}), /無法連線或傳輸中斷/)
    assert.deepEqual(await generateLyrics({}), song)
  }
})

test('accepts missing statistics and unknown stop reasons', async (t) => {
  for (const generation of [undefined, { truncated: null }, { truncated: true }]) {
    const result = generation ? { ...song, generation } : song
    t.mock.method(globalThis, 'fetch', async () => Response.json(result))
    assert.deepEqual(await generateLyrics({}), result)
    t.mock.restoreAll()
  }
})

test('rejects malformed responses before replacing the last song', async (t) => {
  for (const data of [null, {}, { ...song, lyrics: ' ' }, { ...song, model: null },
    { ...song, generation: [] }, { ...song, generation: { truncated: 'false' } }]) {
    t.mock.method(globalThis, 'fetch', async () => Response.json(data))
    await assert.rejects(generateLyrics({}), /生成結果/)
    t.mock.restoreAll()
  }
  t.mock.method(globalThis, 'fetch', async () => new Response('invalid'))
  await assert.rejects(generateLyrics({}), /解析/)
})

test('passes the abort signal through without reporting a network failure', async (t) => {
  const controller = new AbortController()
  t.mock.method(globalThis, 'fetch', (_, { signal }) => new Promise((_, reject) => {
    signal.addEventListener('abort', () => reject(signal.reason), { once: true })
  }))
  const request = generateLyrics({}, controller.signal)
  controller.abort()
  await assert.rejects(request, { name: 'AbortError' })
})
