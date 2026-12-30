<script setup>
import { computed, shallowRef, watch } from 'vue'
import { useScore } from '../composables/useScore'
import ScoreView from './ScoreView.vue'

const props = defineProps({ snapshot: { type: Object, required: true } })
const { qpm, valid, score, pending, error, convert, cancel } = useScore(() => props.snapshot)
const tune = shallowRef(null)
const rendering = computed(() => !!score.value && !tune.value)
watch(score, () => { tune.value = null }, { flush: 'sync' })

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
          required :aria-invalid="!valid">
      </label>
      <button type="submit" :disabled="!valid || pending || rendering">
        {{ error ? '重試' : score ? '重新顯示' : '顯示樂譜' }}
      </button>
      <button v-if="pending || rendering" type="button" @click="cancel">取消</button>
    </form>
    <p v-if="!valid" role="alert">請輸入 1 到 2147483647 的整數速度。</p>
    <p v-else-if="error" role="alert">{{ error }}{{ score ? ' 已保留上次樂譜。' : '' }}</p>
    <p role="status">{{ pending ? '正在轉換樂譜…' : rendering ? '正在排譜…' : '' }}</p>
    <ScoreView v-if="score" :abc="score.abc" :revision="score.revision"
      @ready="finish" @error="finish" />
  </section>
</template>

<style scoped>
.score { margin-top: 24px; padding-top: 18px; border-top: 1px solid #dfe8e5; }
h3, p { margin: 0; }
form { display: flex; align-items: end; gap: 12px; flex-wrap: wrap; margin: 14px 0; }
label { display: grid; gap: 6px; font-size: 14px; font-weight: 600; }
input, button { font: inherit; font-size: 16px; padding: 10px 12px; border-radius: 9px; border: 1px solid #bacbc6; }
input { width: 120px; box-sizing: border-box; }
button { cursor: pointer; color: #115648; background: white; }
button[type=submit] { color: white; background: #116555; }
button:disabled { opacity: .6; cursor: not-allowed; }
[role=alert] { color: #a62529; }
</style>
