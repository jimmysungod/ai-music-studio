<script setup>
import { ref, watchPostEffect } from 'vue'

const props = defineProps({
  abc: { type: String, required: true },
  revision: { type: Number, required: true }
})
const emit = defineEmits(['ready', 'error'])
const paper = ref(null)

watchPostEffect(async onCleanup => {
  const target = paper.value
  const { abc, revision } = props
  if (!target) return
  let active = true
  onCleanup(() => {
    active = false
    target.replaceChildren()
  })
  try {
    const { default: abcjs } = await import('abcjs')
    if (!active) return
    const tunes = abcjs.renderAbc(target, abc, { responsive: 'resize' })
    if (tunes.length !== 1 || tunes[0].warnings?.length || !target.querySelector('svg')) {
      throw new Error('Invalid score')
    }
    emit('ready', revision, tunes[0])
  } catch {
    if (!active) return
    target.replaceChildren()
    emit('error', revision)
  }
})
</script>

<template>
  <div ref="paper" class="score-paper" role="img" aria-label="旋律五線譜"></div>
</template>

<style scoped>
.score-paper { color: #18362f; background: white; border-radius: 10px; overflow-x: auto; }
</style>
