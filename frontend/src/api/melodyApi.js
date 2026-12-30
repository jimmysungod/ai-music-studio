import { semitone, tonics } from './chordApi.js'

const labels = new Map([
  ['OUT_OF_KEY', '調外音'],
  ['ACCENT_NON_CHORD', '強拍非和弦音'],
  ['HELD_NON_CHORD', '延音跨入新和弦']
])

export function validRange(low, high) {
  return Number.isInteger(low) && Number.isInteger(high) && low >= 0 && high <= 127 && low <= high
}

export function midiName(value) {
  if (!validRange(value, value)) return '—'
  const names = ['C', 'C♯', 'D', 'D♯', 'E', 'F', 'F♯', 'G', 'G♯', 'A', 'A♯', 'B']
  return names[value % 12] + (Math.floor(value / 12) - 1)
}

function invalid() {
  throw new Error('旋律資料不完整或與和弦稿不符，請重新生成。')
}

function readEvent(event, range) {
  if (!Number.isInteger(event?.steps) || event.steps <= 0) invalid()
  const { type, steps, pitchClass, octave } = event
  if (type === 'REST') {
    if ('pitchClass' in event || 'octave' in event) invalid()
    return { label: '休止', rest: true, steps, warnings: [] }
  }
  if (type !== 'NOTE' || !tonics.includes(pitchClass) || !Number.isInteger(octave)) invalid()
  const midi = (octave + 1) * 12 + semitone(pitchClass)
  if (midi < range.lowMidi || midi > range.highMidi) invalid()
  return { label: pitchClass + octave, rest: false, steps, warnings: [] }
}

export function readMelody(body, request) {
  const bars = body?.melody?.measures
  const { context, range, progression } = request
  if (body?.schemaVersion !== '1.0.0' || typeof body.model !== 'string' || !body.model.trim() ||
      !Array.isArray(bars) || bars.length !== context.measureCount || !Array.isArray(body.warnings)) invalid()
  const capacity = context.meter.numerator * 16 / context.meter.denominator
  const measures = bars.map(bar => {
    if (!Array.isArray(bar?.events) || bar.events.length > capacity) invalid()
    const events = bar.events.map(event => readEvent(event, range))
    if (events.reduce((total, event) => total + event.steps, 0) !== capacity) invalid()
    return events
  })
  if (!measures.some(bar => bar.some(event => !event.rest))) invalid()

  for (const warning of body.warnings) {
    if (typeof warning?.path !== 'string') invalid()
    const match = /^\/measures\/(\d+)\/events\/(\d+)$/.exec(warning?.path)
    const event = match && measures[match[1]]?.[match[2]]
    if (!event || event.rest || !labels.has(warning.code)) invalid()
    let label = labels.get(warning.code)
    if (warning.code !== 'OUT_OF_KEY') {
      if (typeof warning.chordPath !== 'string') invalid()
      const chord = /^\/progression\/measures\/(\d+)\/chords\/(\d+)$/.exec(warning.chordPath)
      if (!chord || chord[1] !== match[1] || !progression.measures[chord[1]].chords[chord[2]]) invalid()
      label += ' · 和弦 ' + (Number(chord[2]) + 1)
    } else if (warning.chordPath != null) invalid()
    if (event.warnings.includes(label)) invalid()
    event.warnings.push(label)
  }
  const snapshot = structuredClone({ request, melody: body.melody })
  return { measures, range: snapshot.request.range, snapshot, model: body.model, warningCount: body.warnings.length }
}

function failure(status, body) {
  if (status === 400) return '請檢查音域和和弦稿設定。'
  if (status === 504) return '模型回應逾時，請稍後重試。'
  if (status !== 502) return '無法生成旋律，請稍後重試。'
  if (body?.code === 'TRUNCATED') return '旋律遭截斷，請減少和弦小節數後重試。'
  const location = /^\/measures\/(\d+)\/events(?:\/(\d+))?/.exec(body?.path)
  if (location) {
    const bar = '第 ' + (Number(location[1]) + 1) + ' 小節'
    const event = location[2] ? '第 ' + (Number(location[2]) + 1) + ' 個事件' : ''
    return bar + event + (body.code === 'PITCH_OUT_OF_RANGE' ? '超出音域' : '未通過驗證') + '，請重新生成。'
  }
  return '模型未產生有效旋律，請確認 Ollama 狀態後重試。'
}

export async function generateMelody(request, signal) {
  const payload = JSON.stringify(request)
  let response, text
  try {
    response = await fetch('/api/melodies/generate', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: payload, signal
    })
    text = await response.text()
  } catch (error) {
    if (signal?.aborted) throw error
    throw new Error('連線中斷，請確認網路與後端服務。')
  }
  let body
  try { body = JSON.parse(text) } catch {
    if (response.ok) invalid()
  }
  if (!response.ok) throw new Error(failure(response.status, body))
  return readMelody(body, JSON.parse(payload))
}
