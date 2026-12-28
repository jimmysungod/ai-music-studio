// Keep the same sampling controls as the M03-09 temperature study.
function preset(label, temperature) {
  return { label, options: { temperature, topK: 20, topP: 0.8 } }
}

export const lyricsPresets = {
  stable: preset('穩定', 0.3),
  balanced: preset('平衡', 0.7),
  creative: preset('創意', 1.0)
}
