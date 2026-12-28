import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { join } from 'node:path'

const directory = process.argv[2]
assert.ok(directory, '請提供模板比較批次目錄')
const versions = ['1.0.0', '1.1.0']
const systems = new Map()
const rows = []

// Diagnostic only. Allow a single trailing enumeration comma on a known heading.
function inspectLines(lyrics) {
  const groups = []
  const lines = lyrics.split(/\r?\n/u).map(line => line.trim()).filter(Boolean)
  const title = lines.shift()
  if (!title?.startsWith('歌名：')) return null
  for (const line of lines) {
    const match = /^(主歌一|副歌|主歌二|橋段)、?$/u.exec(line)
    if (match) groups.push({ heading: match[1], lines: [] })
    else if (groups.length) groups.at(-1).lines.push(line)
    else return null
  }
  const counts = groups.flatMap(g => g.lines.map(line => line.match(/\p{Script=Han}/gu)?.length ?? 0))
  const chorus = groups.filter(g => g.heading === '副歌')
  return {
    headings: groups.map(g => g.heading).join('/'),
    sameChorus: chorus.length === 2 && chorus.every(g => g.lines.length === 4)
      && chorus[0].lines.every((line, i) => line === chorus[1].lines[i]),
    valid: counts.filter(n => n >= 8 && n <= 12).length,
    total: counts.length
  }
}

for (const scene of ['rain', 'station', 'stage']) {
  const id = scene + '-zh-Hant'
  let baseline
  const firstRound = new Map()
  for (const round of [1, 2]) {
    for (const version of versions) {
      const file = join(directory, [id, round, version].join('-') + '.json')
      const { suite, model, trial, lyrics, generation, report } = JSON.parse(readFileSync(file, 'utf8'))
      const { prompt, example, position } = trial
      assert.equal(suite, 'lyrics-baseline-v1')
      assert.equal(model, 'qwen3:4b-instruct')
      assert.equal(example.id, id)
      assert.equal(trial.round, round)
      assert.equal(position, version === versions[0] ? round : 3 - round)
      assert.deepEqual(prompt.template, { id: 'lyrics-zh-Hant', version })
      if (!systems.has(version)) systems.set(version, prompt.system)
      assert.equal(prompt.system, systems.get(version))
      const r = example.request
      assert.deepEqual([r.temperature, r.topK, r.topP, r.seed, r.numPredict, r.numCtx], [0.7, 20, 0.8, 42, 512, 4096])
      baseline ??= { example, user: prompt.user }
      assert.deepEqual({ example, user: prompt.user }, baseline)
      assert.ok(lyrics.trim())
      if (round === 1) firstRound.set(version, lyrics)
      const { title, sections, lineCounts, chorus, han } = report
      assert.equal(han.total, lineCounts.reduce((sum, n) => sum + n, 0))
      rows.push({ scene, round, version, title, sections, lines: lineCounts.join('/'), chorus,
        truncated: generation.truncated, valid: han.inRange, total: han.total,
        same: round === 2 ? lyrics === firstRound.get(version) : null,
        copied: lyrics.replace(/[，,\s]/gu, '').includes('紙船穿過橋星光落滿河'),
        diagnostic: inspectLines(lyrics) })
    }
  }
}
assert.notEqual(systems.get(versions[0]), systems.get(versions[1]))
console.table(rows.map(({ diagnostic, ...row }) => row))
console.table(rows.map(({ scene, round, version, diagnostic }) => ({ scene, round, version, ...diagnostic })))
console.table(versions.map(version => {
  const group = rows.filter(r => r.version === version)
  const count = predicate => group.filter(predicate).length
  const sum = key => group.reduce((n, r) => n + r[key], 0)
  return { version, n: group.length, title: count(r => r.title), sections: count(r => r.sections),
    fourLines: count(r => r.lines === '4/4/4/4/4'), chorus: count(r => r.chorus),
    truncated: count(r => r.truncated === true), unknown: count(r => r.truncated == null),
    han: sum('total') ? sum('valid') + '/' + sum('total') : 'NA',
    samePairs: count(r => r.same), copied: count(r => r.copied) }
}))
