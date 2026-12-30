export function validTempo(qpm) {
  return Number.isInteger(qpm) && qpm > 0 && qpm <= 2147483647
}

// Accept only the single-tune envelope and body alphabet emitted by M09.
export function readScore(body, qpm) {
  const abc = body?.abc
  if (body?.schemaVersion !== '1.0.0' || Object.keys(body).length !== 2 ||
      typeof abc !== 'string' || !abc.endsWith(' |]\n')) return null
  const lines = abc.slice(0, -1).split('\n')
  if (lines.length < 7 || lines.length > 14 ||
      lines[0] !== 'X:1' || lines[1] !== 'T:Untitled' ||
      !/^M:(?:[2-5]\/4|(?:6|7|9|12)\/8)$/.test(lines[2]) ||
      lines[3] !== 'L:1/16' || lines[4] !== 'Q:1/4=' + qpm ||
      !/^K:[A-G][#b]?m?$/.test(lines[5])) return null
  const bars = lines.slice(6)
  const token = /^(?:"[A-G][#b]?m?(?:\/[A-G][#b]?)?")?(?:z|[_^=]?(?:[A-G],{0,6}|[a-g]'{0,4}))(?:24|16|12|[23468])?-?$/
  for (const [i, bar] of bars.entries()) {
    const parts = bar.split(' ')
    if (parts.pop() !== (i === bars.length - 1 ? '|]' : '|') ||
        !bar.startsWith('"') || parts.length > 24 || !parts.every(part => token.test(part))) return null
  }
  return abc
}

export async function fetchScore(snapshot, qpm, signal) {
  let response
  try {
    response = await fetch('/api/scores/abc', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ request: snapshot.request, melody: snapshot.melody, qpm }), signal
    })
  } catch {
    throw new Error('無法連線至樂譜服務，請稍後重試。')
  }
  if (response.status === 400) throw new Error('請檢查速度或重新生成旋律。')
  if (response.status === 422) throw new Error('此調號超出七升七降的支援範圍。')
  if (response.status !== 200) throw new Error('樂譜轉換失敗，請稍後重試。')
  const abc = readScore(await response.json().catch(() => null), qpm)
  if (!abc) throw new Error('樂譜資料格式不符，請重試。')
  return abc
}
