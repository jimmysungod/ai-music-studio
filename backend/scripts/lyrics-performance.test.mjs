import assert from 'node:assert/strict'
import test from 'node:test'
import { metrics, summarize } from './lyrics-performance.mjs'

test('converts nanoseconds without rounding intermediate values', () => {
  assert.equal(metrics({ apiDurationNs: 1234567 }).apiMs, 1.234567)
})

test('counts valid zero and excludes missing or negative values per metric', () => {
  const rows = [null, 0, 8, -1].map(n => ({ generation: { promptEvalCount: n } }))
  rows.push({ generation: null })
  const stats = summarize(rows)
  assert.deepEqual(stats.find(s => s.metric === 'promptTokens'), {
    metric: 'promptTokens', valid: 2, missing: 3, median: 4, min: 0, max: 8
  })
  assert.deepEqual(stats.find(s => s.metric === 'tokensPerSecond'), {
    metric: 'tokensPerSecond', valid: 0, missing: 5, median: 'NA', min: 'NA', max: 'NA'
  })
})

test('uses the middle sample even with a large outlier', () => {
  const rows = [12, 1000, 8].map(ms => ({ apiDurationNs: ms * 1e6 }))
  assert.equal(summarize(rows).find(s => s.metric === 'apiMs').median, 12)
})
