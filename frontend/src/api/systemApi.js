
export async function getSystemStatus() {

  const response = await fetch('/api/system/status')

  if (!response.ok) {
    throw new Error(
      `取得系統狀態失敗：${response.status}`
    )
  }

  return await response.json()

}

export async function getSystemInfo() {
  const response = await fetch('/api/system/info')

  if (!response.ok) {
    throw new Error(
      `取得專案資訊失敗：${response.status}`
    )
  }

  return await response.json()
}