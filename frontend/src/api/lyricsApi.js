
export async function generateLyrics(request) {

  const response = await fetch('/api/lyrics/generate', {
    method: 'POST',

    headers: {
      'Content-Type': 'application/json'
    },

    body: JSON.stringify(request)
  })

  if (!response.ok) {
    throw new Error(
      `歌詞生成失敗：HTTP ${response.status}`
    )
  }

  return response.json()
}
