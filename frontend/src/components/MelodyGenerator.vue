<script setup>
import { midiName } from '@/api/melodyApi'
import { useMelody } from '@/composables/useMelody'
import ScorePanel from './ScorePanel.vue'

const props = defineProps({ draft: { type: Object, required: true }, busy: Boolean })
const { low, high, result, pending, valid, error, notice, generate, cancel } = useMelody(() => props.draft)
</script>

<template>
  <section class="melody" aria-labelledby="melody-heading">
    <h2 id="melody-heading">旋律創作</h2>
    <p>沿用上方和弦稿。先試試 C4 到 C5 的音域，或用 MIDI 編號調整高低音。</p>
    <form novalidate @submit.prevent="!busy && generate()">
      <label>最低音 · {{ midiName(low) }}
        <input id="low-midi" v-model.number="low" type="number" min="0" max="127" :aria-invalid="!valid">
      </label>
      <label>最高音 · {{ midiName(high) }}
        <input id="high-midi" v-model.number="high" type="number" min="0" max="127" :aria-invalid="!valid">
      </label>
      <button type="submit" :disabled="busy || !!pending || !valid">
        {{ pending ? '生成中…' : result ? '重新生成旋律' : '生成旋律' }}
      </button>
      <button v-if="pending" type="button" @click="cancel()">取消等待</button>
    </form>
    <p v-if="!valid" role="alert">請輸入 0 至 127 的整數，最低音不可高於最高音。</p>
    <p v-if="error" role="alert">{{ error }}{{ result ? ' 已保留上次旋律。' : '' }}</p>
    <p role="status">{{ pending ? '正在依和弦編寫旋律，首次載入可能需要幾分鐘。' : notice }}</p>

    <article v-if="result" aria-live="polite">
      <h3>旋律草稿 · {{ midiName(result.range.lowMidi) }} – {{ midiName(result.range.highMidi) }}</h3>
      <p v-if="low !== result.range.lowMidi || high !== result.range.highMidi">目前顯示上次音域的結果，重新生成後套用新設定。</p>
      <p>每格為十六分音符。{{ result.warningCount ? '有 ' + result.warningCount + ' 則提示，可保留這些音樂變化。' : '沒有和聲提示。' }}</p>
      <ol class="bars">
        <li v-for="(events, index) in result.measures" :key="index">
          <header>第 {{ index + 1 }} 小節
            <strong>{{ draft.measures[index].map(chord => chord.symbol).join(' → ') }}</strong>
          </header>
          <ol class="events">
            <li v-for="(event, i) in events" :key="i" :class="{ rest: event.rest }">
              <span>{{ i + 1 }}</span>
              <b>{{ event.label }}</b>
              <small>{{ event.steps }} 格</small>
              <mark v-for="warning in event.warnings" :key="warning">{{ warning }}</mark>
            </li>
          </ol>
        </li>
      </ol>
      <small>生成模型　{{ result.model }}</small>
    </article>
    <ScorePanel v-if="result" :snapshot="result.snapshot" />
  </section>
</template>

<style scoped>
.melody { padding: clamp(18px, 3vw, 32px); border-top: 1px solid #dfe8e5; overflow-wrap: anywhere; }
h2, h3, p, ol { margin: 0; }
p, small, span { color: #49615c; font-size: 14px; line-height: 1.7; }
p:not(:empty) { margin-top: 8px; }
form { margin: 20px 0 0; display: flex; gap: 12px; align-items: end; flex-wrap: wrap; }
label { display: grid; gap: 7px; font-size: 14px; font-weight: 600; flex: 0 1 140px; min-width: 100px; }
input, button { font: inherit; font-size: 16px; padding: 10px 14px; border: 1px solid #bacbc6; border-radius: 9px; background: white; color: #115648; }
input { width: 100%; box-sizing: border-box; }
button { cursor: pointer; }
button[type=submit] { background: #116555; color: white; border-color: transparent; font-weight: 600; }
button:disabled { opacity: .6; cursor: not-allowed; }
[role=alert] { color: #a62529; }
article { margin-top: 24px; }
ol { list-style: none; padding: 0; }
.bars { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); gap: 12px; margin: 14px 0; }
.bars > li { border: 1px solid #cbded8; border-radius: 12px; overflow: hidden; }
header { background: #edf6f2; color: #115648; display: flex; justify-content: space-between; padding: 10px 14px; }
.events { padding: 4px 14px; }
.events li { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; padding: 8px 0; }
.events li + li { border-top: 1px solid #edf1ef; }
span { width: 22px; }
b { min-width: 50px; }
.rest b { color: #61746e; font-weight: 400; }
mark { font-size: 13px; border-radius: 6px; padding: 3px 6px; background: #fff0cf; color: #824400; }
</style>
