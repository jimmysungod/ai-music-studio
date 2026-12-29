import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue'
import { generateMelody, validRange } from '../api/melodyApi.js'

export function useMelody(source) {
  const low = ref(60)
  const high = ref(72)
  const result = shallowRef(null)
  const pending = shallowRef(null)
  const error = ref('')
  const notice = ref('')
  const valid = computed(() => validRange(low.value, high.value))

  function cancel(message = '已取消等待。') {
    const job = pending.value
    if (!job) return
    pending.value = null
    clearTimeout(job.timer)
    job.controller.abort()
    notice.value = message
  }

  watch(source, () => {
    cancel()
    result.value = null
    error.value = ''
    notice.value = '和弦稿已更新，請重新生成旋律。'
  }, { flush: 'sync' })

  watch([low, high], () => {
    error.value = notice.value = ''
    cancel('音域已變更，已取消等待。')
  }, { flush: 'sync' })
  onScopeDispose(() => cancel())

  async function generate() {
    if (!valid.value || pending.value) return
    const draft = source()
    const request = {
      context: draft.request, progression: draft.progression,
      range: { lowMidi: low.value, highMidi: high.value }
    }
    error.value = notice.value = ''
    const job = { controller: new AbortController() }
    pending.value = job
    job.timer = setTimeout(() => {
      if (pending.value !== job) return
      cancel('')
      error.value = '等待旋律逾時，請稍後重試。'
    }, 200_000)
    try {
      const melody = await generateMelody(request, job.controller.signal)
      if (pending.value === job) result.value = melody
    } catch (err) {
      if (pending.value === job) error.value = err.message
    } finally {
      clearTimeout(job.timer)
      if (pending.value === job) pending.value = null
    }
  }
  return { low, high, result, pending, valid, notice, error, generate, cancel }
}
