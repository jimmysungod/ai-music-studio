<script setup>
import { computed, inject, nextTick, ref, shallowRef, watch } from 'vue'
import { useScorePlayback } from '../composables/useScorePlayback'
import { useScore } from '../composables/useScore'
import ScoreView from './ScoreView.vue'

const props = defineProps({ snapshot: { type: Object, required: true } })
const { qpm, valid, score, pending, error, convert, cancel } = useScore(() => props.snapshot)
const tune = shallowRef(null)
const steps = computed(() => props.snapshot.melody.measures
  .flatMap(measure => measure.events).reduce((sum, event) => sum + event.steps, 0))
const { state, failure, toggle, stop: stopPlayback } =
  useScorePlayback(tune, inject('scorePageActive', ref(true)), qpm, steps)
const labels = { ready: '就緒', preparing: '準備中', playing: '播放中', paused: '已暫停' }
const captions = { ready: '播放', preparing: '準備中…', playing: '暫停', paused: '繼續' }
const submit = ref(null)
const stop = ref(null)
const rendering = computed(() => !!score.value && !tune.value)
const busy = computed(() => pending.value || rendering.value)
const count = computed(() => props.snapshot.melody.measures.length)
const status = computed(() => {
  if (pending.value) return '正在轉換樂譜…'
  if (rendering.value) return '正在排譜…'
  return tune.value ? `已顯示 ${count.value} 小節 · 每分鐘 ${qpm.value} 個四分音符` : ''
})
watch(score, () => { tune.value = null }, { flush: 'sync' })

watch(busy, async value => {
  const from = value ? submit.value : stop.value
  if (document.activeElement !== from) return
  await nextTick()
  if (value === busy.value) (value ? stop.value : submit.value)?.focus({ preventScroll: true })
})

function finish(revision, rendered) {
  if (score.value?.revision !== revision) return
  tune.value = rendered
  if (!rendered) {
    score.value = null
    error.value = '無法顯示五線譜，請重試。'
  }
}
</script>

<template>
  <section class="score" aria-labelledby="score-heading">
    <h3 id="score-heading">五線譜</h3>
    <form @submit.prevent="convert">
      <label>速度（QPM）
        <input v-model.number="qpm" type="number" min="1" max="2147483647" step="1"
          required :aria-invalid="!valid" :aria-describedby="valid ? undefined : 'tempo-error'">
      </label>
      <button ref="submit" type="submit" :disabled="!valid || busy">
        {{ busy ? '處理中…' : error ? '重試' : score ? '重新顯示' : '顯示樂譜' }}
      </button>
      <button v-if="busy" ref="stop" type="button" @click="cancel">取消</button>
    </form>
    <p v-if="!valid" id="tempo-error" role="alert">請輸入 1 到 2147483647 的整數速度。</p>
    <p v-else-if="error" role="alert">{{ error }}{{ score ? ' 已保留上次樂譜。' : '' }}</p>
    <p role="status" aria-live="polite" aria-atomic="true">{{ status }}</p>
    <div v-if="tune" class="transport" role="group" aria-label="旋律試聽">
      <button type="button" :disabled="state === 'preparing'" @click="toggle">
        {{ failure ? '重試播放' : captions[state] }}
      </button>
      <button type="button" :disabled="state === 'ready'" @click="stopPlayback">停止</button>
      <p v-if="failure" role="alert">{{ failure }}</p>
      <p v-else role="status">旋律試聽 · {{ labels[state] }}</p>
    </div>
    <div :aria-busy="busy">
      <ScoreView v-if="score" :abc="score.abc" :revision="score.revision"
        @ready="finish" @error="finish" />
    </div>
  </section>
</template>

<style scoped>
.score { margin-top: 24px; padding-top: 18px; border-top: 1px solid #dfe8e5; min-width: 0; }
.score :deep(:focus-visible) { outline: 3px solid #116555; outline-offset: 3px; }
[role=status] { font-size: 14px; color: #49615c; }
h3, p { margin: 0; }
form, .transport { display: flex; align-items: end; gap: 12px; flex-wrap: wrap; margin: 14px 0; }
.transport { align-items: center; }
.transport button { min-height: 44px; }
label { display: grid; gap: 6px; font-size: 14px; font-weight: 600; }
input, button { font: inherit; font-size: 16px; padding: 10px 12px; border-radius: 9px; border: 1px solid #bacbc6; }
input { width: 120px; box-sizing: border-box; }
button { cursor: pointer; color: #115648; background: white; }
button[type=submit] { color: white; background: #116555; }
button:disabled { opacity: .6; cursor: not-allowed; }
[role=alert] { color: #a62529; }
</style>
