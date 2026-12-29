const pitches = { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 }
const shifts = { '': 0, '#': 1, b: -1 }
export const tonics = Object.keys(pitches).flatMap(name => Object.keys(shifts).map(sign => name + sign))

export function semitone(name) {
  return pitches[name[0]] + shifts[name.slice(1)]
}

export function describeChord(chord) {
  if (!tonics.includes(chord?.root) || !tonics.includes(chord.bass) ||
      !['MAJOR', 'MINOR'].includes(chord.quality) ||
      !Number.isInteger(chord.units) || chord.units < 1) return null
  const minor = chord.quality === 'MINOR'
  const offset = (semitone(chord.bass) - semitone(chord.root) + 12) % 12
  const inversion = [0, minor ? 3 : 4, 7].indexOf(offset)
  if (inversion < 0) return null
  const suffix = chord.bass === chord.root ? '' : '/' + chord.bass
  return {
    symbol: chord.root + (minor ? 'm' : '') + suffix,
    position: ['原位', '第一轉位', '第二轉位'][inversion],
    units: chord.units
  }
}

function invalid() {
  throw new Error('和弦結果格式不完整或與設定不符，請重新生成。')
}

export function readProgression(body, request) {
  const bars = body?.progression?.measures
  if (body?.schemaVersion !== '1.0.0' || typeof body.model !== 'string' || !body.model.trim() ||
      !Array.isArray(bars) || bars.length !== request.measureCount || !Array.isArray(body.warnings)) invalid()

  const measures = bars.map(bar => {
    if (!Array.isArray(bar?.chords) || ![1, 2].includes(bar.chords.length)) invalid()
    const chords = bar.chords.map(describeChord)
    if (chords.includes(null) || chords.reduce((sum, c) => sum + c.units, 0) !== request.meter.numerator) invalid()
    return chords
  })
  for (const warning of body.warnings) {
    if (warning?.code !== 'OUT_OF_KEY' || typeof warning.path !== 'string') invalid()
    const match = /^\/measures\/(\d+)\/chords\/(\d+)$/.exec(warning.path)
    const chord = match && measures[match[1]]?.[match[2]]
    if (!chord || chord.outOfKey) invalid()
    chord.outOfKey = true
  }
  return {
    measures, model: body.model, warningCount: body.warnings.length,
    request: structuredClone(request), progression: structuredClone(body.progression)
  }
}

function failureMessage(status, body) {
  if (status === 400) return '請檢查調性、拍號和小節數後重試。'
  if (status === 504) return '模型回應逾時，請稍後重試。'
  if (status === 502) {
    const bar = /^\/measures\/(\d+)\/chords/.exec(body?.path)
    if (bar && ['MEASURE_UNDERFULL', 'MEASURE_OVERFLOW'].includes(body.code) &&
        Number.isInteger(body.expected) && Number.isInteger(body.actual)) {
      return '第 ' + (Number(bar[1]) + 1) + ' 小節時值不符，預期 ' + body.expected +
        ' 單位，實際 ' + body.actual + ' 單位。請重新生成。'
    }
    if (body?.code === 'TRUNCATED') return '生成結果遭截斷，請減少小節數後重試。'
    return '模型未產生有效和弦，請確認 Ollama 狀態後重試。'
  }
  return '無法生成和弦，請稍後重試。'
}

export async function generateChords(request, signal) {
  let response
  let text
  try {
    response = await fetch('/api/chords/generate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(request),
      signal
    })
    text = await response.text()
  } catch (error) {
    if (signal?.aborted) throw error
    throw new Error('連線中斷，請確認網路與後端服務。')
  }
  let body
  try {
    body = JSON.parse(text)
  } catch {
    if (response.ok) invalid()
  }
  if (!response.ok) throw new Error(failureMessage(response.status, body))
  return readProgression(body, request)
}
