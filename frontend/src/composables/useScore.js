import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue'
import { fetchScore, validTempo } from '../api/scoreApi.js'

export function useScore(source) {
  const qpm = ref(120)
  const valid = computed(() => validTempo(qpm.value))
  const score = shallowRef(null)
  const pending = ref(false)
  const error = ref('')
  let revision = 0
  let controller
  let timer

  function cancel() {
    revision++
    clearTimeout(timer)
    controller?.abort()
    controller = undefined
    pending.value = false
    score.value = null
    error.value = ''
  }

  watch([source, qpm], cancel, { flush: 'sync' })
  onScopeDispose(cancel)

  async function convert() {
    if (pending.value || !valid.value || !source()) return
    const id = ++revision
    error.value = ''
    pending.value = true
    controller = new AbortController()
    timer = setTimeout(() => {
      if (revision !== id) return
      cancel()
      error.value = '樂譜轉換逾時，請重試。'
    }, 10000)
    try {
      const abc = await fetchScore(source(), qpm.value, controller.signal)
      if (revision === id) score.value = { abc, revision: id }
    } catch (err) {
      if (revision === id) error.value = err.message
    } finally {
      if (revision === id) {
        clearTimeout(timer)
        controller = undefined
        pending.value = false
      }
    }
  }

  return { qpm, valid, score, pending, error, convert, cancel }
}
