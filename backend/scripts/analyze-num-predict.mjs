import { readFileSync } from 'node:fs'

const headings = ['主歌一', '副歌', '主歌二', '副歌', '橋段']
function inspect(limit, seed) {
  const path = new URL('../target/num-predict-study/' + limit + '-' + seed + '.json', import.meta.url)
  const { lyrics, generation } = JSON.parse(readFileSync(path, 'utf8'))
  const lines = lyrics.split(/\r?\n/).map(line => line.trim()).filter(Boolean)
  const structure = lines.length === 26 && lines[0].startsWith('歌名：') &&
    headings.every((heading, index) => lines[1 + 5 * index] === heading) &&
    lines.filter(line => headings.includes(line)).length === 5
  return { ...generation, structure }
}

console.table([32, 64, 128, 256, 512, 1024].map(limit => {
  const rows = [42, 123, 2026].map(seed => inspect(limit, seed))
  const tokens = rows.reduce((sum, row) => sum + row.evalCount, 0)
  const seconds = rows.reduce((sum, row) => sum + row.evalDurationNs, 0) / 1e9
  return {
    limit,
    counts: rows.map(row => row.evalCount).join('/'),
    reasons: rows.map(row => row.doneReason).join('/'),
    structure: rows.filter(row => row.structure).length,
    meanSeconds: (seconds / rows.length).toFixed(3),
    tokensPerSecond: seconds > 0 ? (tokens / seconds).toFixed(1) : null
  }
}))
