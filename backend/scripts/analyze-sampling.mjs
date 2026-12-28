import { readFileSync } from 'node:fs'

const segmenter = new Intl.Segmenter('zh-TW', { granularity: 'word' })
const headers = ['主歌一', '副歌', '主歌二', '副歌', '橋段']

function inspect(directory, value, seed) {
  const file = new URL('../target/' + directory + '/' + value + '-' + seed + '.txt', import.meta.url)
  const lines = readFileSync(file, 'utf8').split(/\r?\n/).map(s => s.trim()).filter(Boolean)
  const sections = []
  for (const line of lines.slice(1)) {
    if (headers.includes(line)) sections.push({ title: line, lyrics: [] })
    else if (sections.length) sections.at(-1).lyrics.push(line)
    else throw new Error('無法辨識第一個段落 ' + file)
  }

  const structure = lines[0].startsWith('歌名：') && sections.length === headers.length &&
    sections.every((s, i) => s.title === headers[i] && s.lyrics.length === 4)
  const lyrics = sections.flatMap(s => s.lyrics)
  const inRange = lyrics.filter(line => {
    const count = line.match(/\p{Script=Han}/gu)?.length ?? 0
    return count >= 8 && count <= 12
  }).length

  // 排除預期重複的第二段副歌，額外副歌仍納入統計。
  const refrain = sections.filter(s => s.title === '副歌')
  const repeated = refrain.length >= 2 && refrain[0].lyrics.join('\n') === refrain[1].lyrics.join('\n')
  const sample = sections.filter(s => !repeated || s !== refrain[1]).flatMap(s => s.lyrics)
  const words = [...segmenter.segment(sample.join('\n'))].filter(w => w.isWordLike).map(w => w.segment)
  return { text: lines.join('\n'), structure, total: lyrics.length, inRange,
    duplicates: sample.length - new Set(sample).size, words }
}

export function analyze(directory, parameter, values) {
  console.table(values.map(value => {
    const songs = [42, 123, 2026].map(seed => inspect(directory, value, seed))
    const sum = field => songs.reduce((total, song) => total + song[field], 0)
    const words = songs.flatMap(s => s.words)
    return { [parameter]: value, texts: new Set(songs.map(s => s.text)).size,
      structure: songs.filter(s => s.structure).length,
      length: sum('inRange') + '/' + sum('total'), duplicates: sum('duplicates'),
      distinctWords: new Set(words).size, words: words.length }
  }))
}
