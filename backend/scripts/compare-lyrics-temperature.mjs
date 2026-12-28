import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const [run, previous] = process.argv.slice(2)
assert.ok(run, '請提供溫度實驗批次目錄')
const temperatures = ['0.3', '0.7', '1.0']
const languages = ['zh-Hant', 'en', 'ja']
const rows = []
const read = path => JSON.parse(readFileSync(path, 'utf8'))
const templates = new Map()
let reproduced = 0

for (const language of languages) {
  for (const scene of ['rain', 'station', 'stage']) {
    const id = scene + '-' + language
    const file = id + '.json'
    const baseline = read(join(run, '0.7', file))
    const { request, template, result } = baseline
    assert.deepEqual([request.temperature, request.topK, request.topP, request.seed, request.numPredict, request.numCtx],
      [0.7, 20, 0.8, 42, 512, 4096])
    assert.equal(template.id, 'lyrics-' + language)
    assert.ok(template.version)
    if (!templates.has(language)) templates.set(language, template)
    assert.deepEqual(template, templates.get(language))
    assert.equal(result.model, 'qwen3:4b-instruct')
    if (previous) {
      const old = read(join(previous, file))
      assert.equal(old.caseId, id)
      assert.equal(old.suite, baseline.suite)
      assert.deepEqual(old.request, request)
      assert.deepEqual(old.template, template)
      assert.equal(old.result.model, result.model)
      if (old.result.lyrics === result.lyrics) reproduced++
    }
    for (const temperature of temperatures) {
      const sample = read(join(run, temperature, file))
      assert.equal(sample.suite, 'lyrics-baseline-v1')
      assert.equal(sample.caseId, id)
      assert.equal(sample.result.model, result.model)
      assert.deepEqual(sample.template, template)
      assert.deepEqual(sample.request, { ...request, temperature: Number(temperature) })
      const { report, result: { generation } } = sample
      for (const key of ['title', 'sections', 'chorus']) assert.equal(typeof report[key], 'boolean')
      if (language === 'zh-Hant') {
        assert.equal(report.han.total, report.lineCounts.reduce((sum, n) => sum + n, 0))
        assert.ok(report.han.inRange >= 0 && report.han.inRange <= report.han.total)
      }
      const lines = report.lineCounts.join('/')
      rows.push({ temperature, language, id, title: report.title, sections: report.sections,
        lines, chorus: report.chorus, han: report.han, truncated: generation?.truncated })
    }
  }
}

console.table(rows.map(({ han, ...row }) => ({ ...row, han: han ? han.inRange + '/' + han.total : '-' })))
const summary = []
for (const temperature of temperatures) {
  for (const language of ['all', ...languages]) {
    const group = rows.filter(r => r.temperature === temperature && (language === 'all' || r.language === language))
    const count = predicate => group.filter(predicate).length
    const sum = key => group.reduce((n, row) => n + (row.han?.[key] ?? 0), 0)
    const total = sum('total')
    summary.push({ temperature, language, n: group.length, title: count(r => r.title),
      sections: count(r => r.sections), fourLines: count(r => r.lines === '4/4/4/4/4'),
      chorus: count(r => r.chorus), truncated: count(r => r.truncated === true),
      unknown: count(r => r.truncated == null), han: total ? sum('inRange') + '/' + total : '-' })
  }
}
console.table(summary)
if (previous) console.log('0.7 與舊批次逐字相同', reproduced + '/9')
