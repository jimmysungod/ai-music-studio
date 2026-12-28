
const httpErrors = {
  400: '請檢查歌曲資料與進階設定後重試。',
  502: '模型服務未回傳有效歌詞，請確認 Ollama 狀態後重試。',
  503: '生成服務暫時無法使用，請稍後重試。',
  504: '生成服務逾時，請稍後重試。'
}

function isNonBlank(value) {
  return typeof value === 'string' && value.trim().length > 0
}

export async function generateLyrics(request, signal) {
  let response
  let body
  try {
    response = await fetch('/api/lyrics/generate', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(request),
      signal
    })
    if (response.ok) body = await response.text()
  } catch (err) {
    if (signal?.aborted) throw err
    throw new Error('無法連線或傳輸中斷，請檢查網路與後端服務後重試。')
  }

  if (!response.ok) {
    const message = httpErrors[response.status] ?? '歌詞生成失敗，請稍後重試。'
    throw new Error(message + '（HTTP ' + response.status + '）')
  }

  let result
  try {
    result = JSON.parse(body)
  } catch {
    throw new Error('生成服務回傳的格式無法解析，請重試。')
  }
  const stats = result?.generation
  if (!isNonBlank(result?.lyrics) || !isNonBlank(result?.model) ||
      (stats != null && (typeof stats !== 'object' || Array.isArray(stats))) ||
      (stats?.truncated != null && typeof stats.truncated !== 'boolean')) {
    throw new Error('生成結果缺少有效歌詞或模型資訊，請重試。')
  }

  return result
}
