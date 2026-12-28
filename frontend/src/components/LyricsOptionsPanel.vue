<script setup>
import { reactive, ref } from 'vue'
import { lyricsPresets } from '@/config/lyricsPresets'

const mode = ref('custom')
const draft = reactive({})
const emit = defineEmits(['options-change'])
const fields = [
  { key: 'temperature', label: '溫度 Temperature', min: 0, max: 2, step: 'any',
    hint: '0–2，越高越容易選到不同用詞。' },
  { key: 'topK', label: 'Top-K', min: 1, max: 100,
    hint: '整數 1–100，每一步只從機率最高的 K 個詞元中選擇。' },
  { key: 'topP', label: 'Top-P', min: 0, max: 1, step: 'any',
    hint: '大於 0 且不超過 1，依累積機率篩選詞元。值越低，選擇通常越集中。' },
  { key: 'seed', label: '隨機種子 Seed', min: 0, max: 2147483647,
    hint: '整數 0–2147483647，固定種子方便比較不同設定。' },
  { key: 'numPredict', label: '生成上限 Num Predict', min: 1, max: 1024,
    hint: '整數 1–1024，限制生成的詞元數，過低可能截斷歌詞。' },
  { key: 'numCtx', label: '上下文視窗 Context Window', min: 1024, max: 16384,
    hint: '整數 1024–16384，提示詞與歌詞共用的容量。視窗越大，可能需要越多記憶體。' }
]

function isInvalid(field) {
  const value = draft[field.key]
  if (value == null || value === '') return false
  return !Number.isFinite(value) || value < field.min || value > field.max ||
    (field.key === 'topP' && value === 0) ||
    (!field.step && !Number.isInteger(value))
}

function selectMode(nextMode) {
  mode.value = nextMode
  if (nextMode === 'custom') return
  Object.assign(draft, lyricsPresets[nextMode].options)
  publishOptions()
}

function resetOptions() {
  mode.value = 'custom'
  for (const field of fields) delete draft[field.key]
  publishOptions()
}

function updateField(field, input) {
  mode.value = 'custom'
  if (input.value === '' && !input.validity.badInput) {
    delete draft[field.key]
  } else {
    draft[field.key] = input.valueAsNumber
  }

  publishOptions()
}

function publishOptions() {
  const options = {}
  for (const item of fields) {
    if (isInvalid(item)) {
      emit('options-change', { options: {}, error: '請修正進階設定中的 ' + item.label })
      return
    }
    if (item.key in draft) options[item.key] = draft[item.key]
  }
  emit('options-change', { options, error: '' })
}
</script>

<template>
  <details>
    <summary>進階生成設定 · {{ lyricsPresets[mode]?.label ?? '自訂' }}</summary>
    <label>
      創作模式
      <select :value="mode" @change="selectMode($event.target.value)">
        <option value="custom">自訂（保留目前數值）</option>
        <option v-for="(preset, key) in lyricsPresets" :key="key" :value="key">
          {{ preset.label }}
        </option>
      </select>
    </label>
    <small>預設組合會填入溫度、Top-K 和 Top-P，保留種子與資源設定。手動修改會切換為自訂。</small>
    <p>收合後仍會套用已填的設定。留空使用模型預設值。詞元是模型處理文字的單位，一個詞元不一定等於一個字。</p>
    <div class="options">
      <label v-for="field in fields" :key="field.key">
        {{ field.label }}
        <input
          :value="Number.isNaN(draft[field.key]) ? '' : draft[field.key]"
          @input="updateField(field, $event.target)"
          type="number"
          :min="field.min"
          :max="field.max"
          :step="field.step ?? 1"
          :aria-invalid="isInvalid(field)"
          placeholder="模型預設值"
        />
        <small>{{ isInvalid(field) ? '請修正輸入。' : '' }}{{ field.hint }}</small>
      </label>
    </div>
    <div class="reset">
      <button type="button" @click="resetOptions">恢復模型預設值</button>
      <small>清空六項參數，保留歌曲資料與目前歌詞。</small>
    </div>
  </details>
</template>

<style scoped>
details {
  margin-bottom: 16px;
  padding: 14px;
  border: 1px solid #ccc;
  border-radius: 8px;
}

details[open] summary {
  margin-bottom: 10px;
}

summary {
  cursor: pointer;
  font-weight: 600;
}

.reset {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
}

.reset button {
  padding: 8px 12px;
  font: inherit;
  cursor: pointer;
}

.options {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 240px), 1fr));
  gap: 16px;
}

input,
select {
  display: block;
  box-sizing: border-box;
  width: 100%;
  margin: 6px 0;
  padding: 10px;
  font-size: 16px;
}

input[aria-invalid="true"] + small {
  color: #dc2626;
}
</style>
