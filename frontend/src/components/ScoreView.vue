<script setup>
import { ref, watchPostEffect } from 'vue'

const props = defineProps({
  abc: { type: String, required: true },
  revision: { type: Number, required: true }
})
const emit = defineEmits(['ready', 'error'])
const paper = ref(null)
const viewport = ref(null)
const zoom = ref(100)
const minimum = ref(480)
const ready = ref(false)

function move(event) {
  if (event.ctrlKey || event.altKey || event.metaKey || event.shiftKey) return
  const box = event.currentTarget
  switch (event.key) {
    case 'ArrowLeft': box.scrollLeft -= 64; break
    case 'ArrowRight': box.scrollLeft += 64; break
    case 'Home': box.scrollTo(0, 0); break
    case 'End': box.scrollTo(0, box.scrollHeight); break
    default: return
  }
  event.preventDefault()
}

watchPostEffect(async onCleanup => {
  const target = paper.value
  const { abc, revision } = props
  if (!target) return
  ready.value = false
  zoom.value = 100
  viewport.value.scrollTo(0, 0)
  let active = true
  onCleanup(() => {
    active = false
    target.replaceChildren()
  })
  try {
    const { default: abcjs } = await import('abcjs')
    if (!active) return
    const tunes = abcjs.renderAbc(target, abc, { responsive: 'resize', staffwidth: 560 })
    const svg = target.querySelector('svg')
    if (tunes.length !== 1 || tunes[0].warnings?.length || !svg?.querySelector('path')) {
      throw new Error('Invalid score')
    }
    minimum.value = Math.max(480, Math.ceil(svg.viewBox.baseVal.width * 0.9))
    ready.value = true
    emit('ready', revision, tunes[0])
  } catch {
    if (!active) return
    target.replaceChildren()
    emit('error', revision)
  }
})
</script>

<template>
  <div v-if="ready" class="tools" role="group" aria-label="樂譜縮放">
    <button type="button" aria-label="縮小樂譜" :disabled="zoom <= 75" @click="zoom -= 25">−</button>
    <output aria-label="樂譜比例">{{ zoom }}%</output>
    <button type="button" aria-label="放大樂譜" :disabled="zoom >= 200" @click="zoom += 25">＋</button>
    <button type="button" @click="zoom = 100">重設比例</button>
  </div>
  <p v-if="ready" id="score-help">可在譜面內捲動，或按 Tab 進入後用方向鍵移動，Home 和 End 跳至首尾。</p>
  <div ref="viewport" class="score-viewport" role="region" aria-label="五線譜閱覽區"
    :aria-hidden="!ready" :tabindex="ready ? 0 : -1" aria-describedby="score-help" @keydown="move">
    <div class="sheet" :style="{ width: zoom + '%', minWidth: minimum * zoom / 100 + 'px' }">
      <div ref="paper" class="score-paper" role="img" aria-label="旋律五線譜，音符與休止詳見上方旋律草稿"></div>
    </div>
  </div>
</template>

<style scoped>
.tools { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
button { min-width: 44px; min-height: 44px; border-radius: 9px; border: 1px solid #bacbc6;
  background: white; color: #115648; font: inherit; cursor: pointer; }
button:disabled { opacity: .55; cursor: not-allowed; }
output { min-width: 5ch; text-align: center; font-variant-numeric: tabular-nums; }
p { margin: 10px 0; color: #49615c; font-size: 14px; line-height: 1.6; }
.score-viewport { max-height: 65vh; overflow: auto; border: 1px solid #bacbc6;
  border-radius: 10px; background: #edf6f2; }
.score-viewport[aria-hidden=true] { visibility: hidden; max-height: 0; }
.sheet { color: #18362f; background: white; margin: auto; }
</style>
