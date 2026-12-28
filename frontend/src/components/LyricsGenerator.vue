
<script setup>
import { computed, ref } from 'vue'
import { generateLyrics } from '@/api/lyricsApi'
import LyricsOptionsPanel from './LyricsOptionsPanel.vue'

const theme = ref('')
const genre = ref('敬拜詩歌')
const mood = ref('溫暖、充滿盼望')
const lang = ref('繁體中文')
const generationSettings = ref({ options: {}, error: '' })
const inputError = computed(() => {
  if (Array.from(theme.value.trim()).length > 200) return '歌曲主題最多 200 字'
  if (Array.from(mood.value.trim()).length > 100) return '歌曲情緒最多 100 字'
  return generationSettings.value.error
})

const lyrics = ref('')
const model = ref('')
const truncated = ref(false)
const loading = ref(false)
const error = ref('')

async function handleGenerate() {

  if (loading.value || inputError.value) return

  loading.value = true
  error.value = ''
  lyrics.value = ''
  model.value = ''
  truncated.value = false

  try {

    const result = await generateLyrics({
      theme: theme.value,
      genre: genre.value,
      mood: mood.value,
      language: lang.value,
      ...generationSettings.value.options
    })

    lyrics.value = result.lyrics
    model.value = result.model
    truncated.value = result.generation?.truncated === true

  } catch (err) {

    error.value = err.message

  } finally {

    loading.value = false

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

    </form>

    <p v-if="error" class="error">
      {{ error }}
    </p>

    <div v-if="lyrics" class="result">

      <h3>AI 創作結果</h3>

      <p>使用模型：{{ model }}</p>
      <p v-if="truncated" role="status">已達生成長度上限，以下歌詞可能不完整。</p>

      <div class="lyrics">
        {{ lyrics }}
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
