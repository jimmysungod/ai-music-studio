import assert from 'node:assert/strict'
import { test } from 'node:test'
import { generateLyrics } from '../src/api/lyricsApi.js'

const song = { model: 'mock', lyrics: 'sample' }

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
