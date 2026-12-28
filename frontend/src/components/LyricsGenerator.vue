
<script setup>
import { computed, onBeforeUnmount, ref, shallowRef } from 'vue'
import { generateLyrics, generateStructuredLyrics } from '@/api/lyricsApi'
import StructuredLyrics from './StructuredLyrics.vue'
import LyricsOptionsPanel from './LyricsOptionsPanel.vue'

const theme = ref('')
const genre = ref('敬拜詩歌')
const mood = ref('溫暖、充滿盼望')
const lang = ref('繁體中文')
const format = ref('plain')
const generationSettings = ref({ options: {}, error: '' })
const inputError = computed(() => {
  if (Array.from(theme.value.trim()).length > 200) return '歌曲主題最多 200 字'
  if (Array.from(mood.value.trim()).length > 100) return '歌曲情緒最多 100 字'
  return generationSettings.value.error
})

const generationTimeoutMs = 200_000
const result = shallowRef(null)
const active = shallowRef(null)
const loading = computed(() => active.value !== null)
const error = ref('')
const notice = ref('')

function stopRequest() {
  const request = active.value
  if (!request) return
  active.value = null
  clearTimeout(request.timer)
  request.controller.abort()
}

function cancelGeneration() {
  stopRequest()
  notice.value = '已取消等待。本機模型可能仍在運算，可以重新生成。'
}

onBeforeUnmount(stopRequest)

async function handleGenerate() {
  if (loading.value || inputError.value) return

  error.value = ''
  notice.value = ''
  const request = { controller: new AbortController(), language: lang.value, format: format.value }
  active.value = request
  request.timer = setTimeout(() => {
    if (active.value !== request) return
    stopRequest()
    error.value = '等待生成逾時，請確認後端與 Ollama 狀態後重試。'
  }, generationTimeoutMs)

  try {
    const generate = request.format === 'structured' ? generateStructuredLyrics : generateLyrics
    const response = await generate({
      theme: theme.value,
      genre: genre.value,
      mood: mood.value,
      language: request.language,
      ...generationSettings.value.options
    }, request.controller.signal)
    if (active.value === request) {
      result.value = { ...response, format: request.format, language: request.language }
    }
  } catch (err) {
    if (active.value === request) error.value = err.message
  } finally {
    clearTimeout(request.timer)
    if (active.value === request) active.value = null
  }
}
</script>

<template>
  <section class="lyrics-card">

    <h2>AI 歌詞創作助手</h2>

    <LyricsOptionsPanel @options-change="generationSettings = $event" />

    <form @submit.prevent="handleGenerate">

      <label for="theme">歌曲主題</label>
      <input
        id="theme"
        v-model="theme"
        placeholder="請輸入歌曲主題"
        required
      />

      <label for="genre">歌曲曲風</label>
      <select id="genre" v-model="genre">
        <option>敬拜詩歌</option>
        <option>流行音樂</option>
        <option>抒情歌曲</option>
        <option>民謠</option>
        <option>搖滾</option>
      </select>

      <label for="mood">歌曲情緒</label>
      <input
        id="mood"
        v-model="mood"
        required
      />

      <label for="language">歌曲語言</label>
      <label>
        <input type="radio" v-model="lang" value="繁體中文" />
        繁體中文
      </label>

      <label>
        <input type="radio" v-model="lang" value="English" />
        English
      </label>

      <label>
        <input type="radio" v-model="lang" value="日本語" />
        日本語
      </label>

      <label for="lyrics-format">歌詞格式</label>
      <select id="lyrics-format" v-model="format">
        <option value="plain">純文字</option>
        <option value="structured">結構化（歌名與五段歌詞）</option>
      </select>

      <p v-if="inputError" class="error" role="alert">{{ inputError }}</p>
      <button
        type="submit"
        :disabled="
          loading ||
          !!inputError ||
          !theme.trim() ||
          !mood.trim()
        "
      >
        {{ loading ? 'AI 正在創作中...' : '生成歌詞' }}
      </button>
      <button v-if="loading" type="button" @click="cancelGeneration">取消生成</button>

    </form>

    <p v-if="notice" role="status">{{ notice }}</p>
    <p v-if="error" class="error" role="alert">
      {{ error }}
    </p>

    <div v-if="result" class="result">

      <h3>{{ loading || error || notice ? '上次生成結果' : 'AI 創作結果' }}</h3>

      <p>使用模型：{{ result.model }}</p>
      <p v-if="result.generation?.truncated" role="status">已達生成長度上限，以下歌詞可能不完整。</p>

      <StructuredLyrics
        v-if="result.format === 'structured'"
        :song="result.lyrics"
        :language="result.language"
      />
      <div v-else class="lyrics">
        {{ result.lyrics }}
      </div>

    </div>

  </section>
</template>

<style scoped>
.lyrics-card {
  border: 1px solid #ccc;
  border-radius: 12px;
  padding: 24px;
  margin-top: 20px;
}

form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

input,
select,
button {
  padding: 12px;
  font-size: 16px;
}

button {
  cursor: pointer;
}

button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.result {
  margin-top: 24px;
}

.lyrics {
  white-space: pre-wrap;
  line-height: 1.8;
  overflow-wrap: anywhere;
}

.error {
  color: #dc2626;
}
</style>
