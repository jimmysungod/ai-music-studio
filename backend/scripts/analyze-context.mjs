import { readFileSync } from 'node:fs'

const texts = new Map()
const rows = []
const milliseconds = ns => ns == null ? null : +(ns / 1e6).toFixed(2)
for (const context of [1024, 2048, 4096, 8192, 16384]) {
  for (const run of [1, 2]) {
    const file = new URL('../target/context-study/' + context + '-' + run + '.json', import.meta.url)
    const sample = JSON.parse(readFileSync(file, 'utf8'))
    if (sample.requested !== context || sample.run !== run) throw new Error('樣本不符 ' + file)
    const { lyrics, generation: stats } = sample.result
    if (!texts.has(lyrics)) texts.set(lyrics, texts.size + 1)
    rows.push({
      context, run, actual: sample.actual,
      modelMiB: Math.round(sample.vramBytes / 2 ** 20),
      gpuPct: sample.modelBytes > 0 ? +(100 * sample.vramBytes / sample.modelBytes).toFixed(1) : null,
      gpuMiB: sample.gpuUsedMiB, ramMiB: Math.round(sample.ramUsedBytes / 2 ** 20),
      loadMs: milliseconds(stats.loadDurationNs), prompt: stats.promptEvalCount,
      promptMs: milliseconds(stats.promptEvalDurationNs), output: stats.evalCount,
      tps: stats.tokensPerSecond?.toFixed(1), reason: stats.doneReason, textId: texts.get(lyrics)
    })
  }
}
console.table(rows)
