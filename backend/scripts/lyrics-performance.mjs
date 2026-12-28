import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'

const valid = n => Number.isFinite(n) && n >= 0
const ms = ns => valid(ns) ? ns / 1e6 : null
const display = n => valid(n) ? Number(n.toFixed(2)) : 'NA'

export function metrics(row) {
  const stats = row.generation ?? {}
  return {
    apiMs: ms(row.apiDurationNs),
    loadMs: ms(stats.loadDurationNs),
    promptTokens: stats.promptEvalCount,
    promptMs: ms(stats.promptEvalDurationNs),
    outputTokens: stats.evalCount,
    outputMs: ms(stats.evalDurationNs),
    tokensPerSecond: stats.tokensPerSecond
  }
}

export function summarize(rows) {
  const values = rows.map(metrics)
  return Object.keys(metrics({})).map(metric => {
    const samples = values.map(row => row[metric]).filter(valid).sort((a, b) => a - b)
    const n = samples.length
    const middle = Math.floor(n / 2)
    const median = n % 2 ? samples[middle] : (samples[middle - 1] + samples[middle]) / 2
    return { metric, valid: n, missing: rows.length - n, median: display(median),
      min: display(samples[0]), max: display(samples.at(-1)) }
  })
}

function analyze(rows) {
  assert.equal(rows.length, 11)
  const first = rows[0]
  const repeat = rows.at(-1)
  assert.equal(first.phase, 'first')
  assert.equal(repeat.phase, 'repeat')
  assert.deepEqual(repeat.example, first.example)
  assert.deepEqual(repeat.template, first.template)
  const batch = rows.slice(1, -1)
  assert.deepEqual(batch.find(r => r.example.id === first.example.id)?.example, first.example)
  for (const row of rows) assert.equal(row.model, 'qwen3:4b-instruct')
  console.table(rows.map(row => ({
    phase: row.phase, id: row.example.id, loaded: row.loadedBefore ?? 'NA',
    ...Object.fromEntries(Object.entries(metrics(row)).map(([key, value]) => [key, display(value)]))
  })))
  const summary = []
  for (const language of ['zh-Hant', 'en', 'ja']) {
    const group = batch.filter(r => r.phase === 'batch' && r.template.id === 'lyrics-' + language)
    assert.deepEqual(group.map(r => r.example.id).sort(),
      ['rain', 'stage', 'station'].map(scene => scene + '-' + language))
    assert.equal(new Set(group.map(r => r.template.version)).size, 1)
    for (const item of summarize(group)) summary.push({ language, ...item })
  }
  console.table(summary)
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  assert.ok(process.argv[2], '請提供效能批次 JSON 檔案')
  analyze(JSON.parse(readFileSync(process.argv[2], 'utf8')))
}
