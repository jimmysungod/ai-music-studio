import assert from 'node:assert/strict'
import { test } from 'node:test'
import { generateLyrics } from '../src/api/lyricsApi.js'

const song = { model: 'mock', lyrics: 'sample' }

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
