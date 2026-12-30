import { onScopeDispose, ref, watch } from 'vue'

export function renderMelody(context, tune, qpm, steps) {
  const seconds = steps * 15 / qpm
  if (!(seconds > 0 && seconds <= 120)) throw new RangeError()
  const { tracks } = tune.setUpAudio({ chordsOff: true })
  const rate = 22050
  const buffer = context.createBuffer(1, Math.ceil(rate * seconds), rate)
  const samples = buffer.getChannelData(0)
  const notes = tracks.flat().filter(event => event.cmd === 'note')
  if (!notes.length) throw new Error()
  for (const { pitch, start, duration } of notes) {
    const first = Math.round(start * 240 * rate / qpm)
    const end = Math.round((start + duration) * 240 * rate / qpm)
    const frequency = 440 * 2 ** ((pitch - 69) / 12)
    if (!Number.isInteger(pitch) || pitch < 0 || frequency >= rate / 2 ||
        !(first >= 0 && end <= samples.length && end - first >= 3)) throw new Error()
    for (let i = first; i < end; i++) {
      const envelope = Math.min(1, (i - first) / 110, (end - 1 - i) / 440)
      samples[i] = 0.25 * envelope * Math.sin(2 * Math.PI * frequency * (i - first) / rate)
    }
  }
  return buffer
}

export function useScorePlayback(tune, active, qpm, steps, create = () => new AudioContext()) {
  const state = ref('ready')
  const failure = ref('')
  let context, source, buffer, started, timer
  let revision = 0
  let offset = 0

  function detach() {
    if (!source) return
    source.onended = null
    try { source.stop() } catch { /* 尚未啟動 */ }
    source.disconnect()
    source = null
  }

  function stop() {
    revision++
    clearTimeout(timer)
    detach()
    buffer = null
    offset = 0
    state.value = 'ready'
    failure.value = ''
  }

  function fail() {
    stop()
    failure.value = '無法播放，請確認瀏覽器音訊權限與樂譜速度後重試。'
  }

  async function toggle() {
    if (!active.value || !tune.value || state.value === 'preparing') return
    if (source) {
      offset += context.currentTime - started
      detach()
      if (offset >= buffer.duration) return stop()
      state.value = 'paused'
      return
    }
    if (steps.value * 15 / qpm.value > 120) {
      failure.value = '試聽上限為 120 秒，請提高速度後重新顯示樂譜。'
      return
    }
    const job = ++revision
    failure.value = ''
    state.value = 'preparing'
    timer = setTimeout(fail, 12000)
    try {
      if (!context || context.state === 'closed') context = create()
      await context.resume()
      if (job !== revision) return
      clearTimeout(timer)
      if (context.state !== 'running') return fail()
      buffer ??= renderMelody(context, tune.value, qpm.value, steps.value)
      const node = context.createBufferSource()
      source = node
      node.buffer = buffer
      node.connect(context.destination)
      node.onended = () => { if (node === source) stop() }
      started = context.currentTime
      node.start(0, offset)
      state.value = 'playing'
    } catch {
      if (job === revision) fail()
    }
  }

  function visibility() {
    if (document.hidden) stop()
  }
  watch([tune, active, qpm], stop, { flush: 'sync' })
  globalThis.document?.addEventListener('visibilitychange', visibility)
  globalThis.window?.addEventListener('pagehide', stop)
  onScopeDispose(() => {
    stop()
    globalThis.document?.removeEventListener('visibilitychange', visibility)
    globalThis.window?.removeEventListener('pagehide', stop)
    context?.close().catch(() => {})
  })
  return { state, failure, toggle, stop }
}
