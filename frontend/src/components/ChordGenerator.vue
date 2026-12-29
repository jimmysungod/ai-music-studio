<script setup>
import { onBeforeUnmount, ref, shallowRef } from 'vue'
import { generateChords, tonics } from '@/api/chordApi'
import MelodyGenerator from './MelodyGenerator.vue'

const modes = { MAJOR: '大調', NATURAL_MINOR: '自然小調' }
const meters = ['2/4', '3/4', '4/4', '5/4', '6/8', '7/8', '9/8', '12/8']
const tonic = ref('C')
const mode = ref('MAJOR')
const meter = ref('4/4')
const count = ref(4)
const draft = shallowRef(null)
const pending = shallowRef(null)
const error = ref('')
const notice = ref('')

function cancel(timedOut = false) {
  if (!pending.value) return
  const { controller, timer } = pending.value
  pending.value = null
  clearTimeout(timer)
  controller.abort()
  if (timedOut) error.value = '等待和弦逾時，請稍後重試。'
  else notice.value = '已取消等待。'
}

onBeforeUnmount(() => cancel())

async function generate() {
  if (pending.value) return
  const [numerator, denominator] = meter.value.split('/').map(Number)
  const request = {
    key: { tonic: tonic.value, mode: mode.value },
    meter: { numerator, denominator },
    measureCount: count.value
  }
  error.value = notice.value = ''
  const job = { controller: new AbortController(), timer: setTimeout(() => cancel(true), 200_000) }
  pending.value = job
  try {
    const result = await generateChords(request, job.controller.signal)
    if (pending.value === job) draft.value = result
  } catch (err) {
    if (pending.value === job) error.value = err.message
  } finally {
    clearTimeout(job.timer)
    if (pending.value === job) pending.value = null
  }
}
</script>

<template>
  <section class="studio" aria-labelledby="chord-heading">
    <form @submit.prevent="generate">
      <h2 id="chord-heading">和弦創作</h2>
      <p>選擇調性與節奏，讓 AI 為歌曲編排和弦。</p>
      <fieldset :disabled="!!pending">
        <label>主音
          <select id="tonic" v-model="tonic">
            <option v-for="name in tonics" :key="name">{{ name }}</option>
          </select>
        </label>
        <label>調式
          <select id="mode" v-model="mode">
            <option v-for="(name, id) in modes" :key="id" :value="id">{{ name }}</option>
          </select>
        </label>
        <label>拍號
          <select id="meter" v-model="meter">
            <option v-for="value in meters" :key="value">{{ value }}</option>
          </select>
        </label>
        <label>小節數
          <select id="measure-count" v-model="count">
            <option v-for="n in 8" :key="n" :value="n">{{ n }}</option>
          </select>
        </label>
      </fieldset>
      <div class="actions">
        <button type="submit" :disabled="!!pending">{{ pending ? '生成中…' : '生成和弦' }}</button>
        <button v-if="pending" type="button" @click="cancel()">取消等待</button>
        <span v-if="pending || notice" role="status">{{ pending ? '首次載入模型可能需要幾分鐘。' : notice }}</span>
      </div>
      <p v-if="error" class="error" role="alert">{{ error }}{{ draft ? ' 已保留上次結果。' : '' }}</p>
    </form>

    <article v-if="draft" aria-live="polite">
      <h3>和弦進行</h3>
      <p class="summary">
        {{ draft.request.key.tonic }} {{ modes[draft.request.key.mode] }} ·
        {{ draft.request.meter.numerator }}/{{ draft.request.meter.denominator }} ·
        {{ draft.measures.length }} 小節
      </p>
      <ol class="bars">
        <li v-for="(bar, index) in draft.measures" :key="index">
          <span class="number">第 {{ index + 1 }} 小節</span>
          <div class="entries">
            <div v-for="(chord, i) in bar" :key="i" class="entry">
              <strong>{{ chord.symbol }}</strong>
              <span>{{ chord.position }}</span>
              <span>時值 {{ chord.units }}/{{ draft.request.meter.denominator }}</span>
              <mark v-if="chord.outOfKey">調外音</mark>
            </div>
          </div>
        </li>
      </ol>
      <p v-if="draft.warningCount" class="warning">
        {{ draft.warningCount }} 個和弦包含調外音。這可以帶來色彩變化，你可以保留或重新生成。
      </p>
      <p>時值以全音符為單位。和弦符號中的斜線後方是低音。</p>
      <small>生成模型　{{ draft.model }}</small>
    </article>
    <aside v-else>
      <h3>從 4 小節開始</h3>
      <p>初次嘗試可用 C 大調與 4/4 拍。生成和弦後，就能設定音域並創作旋律。</p>
    </aside>
    <MelodyGenerator v-if="draft" :draft="draft" :busy="!!pending" />
  </section>
</template>

<style scoped>
.studio { border: 1px solid #d5dfdc; border-radius: 18px; overflow: hidden; background: white; }
form, article, aside { padding: clamp(18px, 3vw, 32px); }
h2, h3, p { margin: 0; }
h2 { font-size: 24px; }
h3 { font-size: 19px; }
p, small, .actions span { font-size: 14px; color: #49615c; line-height: 1.7; overflow-wrap: anywhere; }
p { margin-top: 8px; }
fieldset, .bars { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px;
  margin: 22px 0 0; padding: 0; border: none; min-width: 0; }
label { font-size: 14px; font-weight: 600; }
select, button { border-radius: 9px; font: inherit; font-size: 16px; padding: 10px; cursor: pointer; }
select { margin-top: 7px; display: block; width: 100%; background: white; border: 1px solid #bacbc6; color: inherit; }
.actions { margin-top: 22px; display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
button { background: white; border: 1px solid #b5cac4; color: #116555; padding: 10px 24px; }
button[type=submit] { color: white; border-color: transparent; background: #116555; font-weight: 600; }
button:hover:not(:disabled) { box-shadow: 0 2px 6px #16443840; }
button:disabled { opacity: .65; cursor: wait; }
article, aside { border-top: 1px solid #dfe8e5; background: #f0f6f3; }
.bars { list-style: none; grid-template-columns: repeat(auto-fit, minmax(min(100%, 198px), 1fr)); margin-bottom: 16px; }
li { background: white; border: 1px solid #cbded8; border-radius: 12px; padding: 14px; }
.number, .entry { font-size: 13px; color: #4a655f; }
.entries { display: flex; margin-top: 12px; }
.entry { flex: 1; display: grid; gap: 4px; justify-items: center; align-content: start; }
.entry + .entry { border-left: 1px solid #d8e3e0; }
strong { font-size: 20px; color: #115648; }
mark, .warning { color: #824400; background: #fff0cf; border-radius: 6px; padding: 2px 6px; }
.warning { padding: 10px; }
.error { color: #a62529; }
@media (max-width: 680px) {
  fieldset { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
