
<script setup>
import { computed, provide, ref, onMounted } from 'vue'
import { getSystemStatus, getSystemInfo } from '@/api/systemApi'
import LyricsGenerator from '@/components/LyricsGenerator.vue'
import ChordGenerator from '@/components/ChordGenerator.vue'

const page = ref('lyrics')
provide('scorePageActive', computed(() => page.value === 'chords'))
const pages = { lyrics: '歌詞創作', chords: '和弦與旋律', system: '系統資訊' }

const systemStatus = ref(null)
const loading = ref(false)
const error = ref('')

async function loadSystemStatus() {
  loading.value = true
  error.value = ''

  try {
    systemStatus.value = await getSystemStatus()
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}

const systemInfo = ref(null)
const loadingInfo = ref(false)
const errorInfo = ref('')

async function loadSystemInfo() {
  loadingInfo.value = true
  errorInfo.value = ''

  try {
    systemInfo.value = await getSystemInfo()
  } catch (err) {
    errorInfo.value = err.message
  } finally {
    loadingInfo.value = false
  }
}

onMounted(() => {
  loadSystemStatus()
  loadSystemInfo()
})
</script>

<template>
  <main class="container">
    <header>
      <h1>
        <svg width="36" height="36" viewBox="0 0 36 36" aria-hidden="true">
          <rect width="36" height="36" rx="10" fill="#116555"/>
          <path d="M8 16v5m5-10v14m5-18v22m5-16v10m5-8v5" stroke="white" stroke-width="2.5" stroke-linecap="round"/>
        </svg>
        AI Music Studio
      </h1>
      <nav aria-label="工作區">
        <button v-for="(label, id) in pages" :key="id" :aria-pressed="page === id"
          :aria-controls="id" @click="page = id">{{ label }}</button>
      </nav>
    </header>
    <LyricsGenerator v-show="page === 'lyrics'" id="lyrics" />
    <ChordGenerator v-show="page === 'chords'" id="chords" />
    <div v-show="page === 'system'" id="system">

    <section class="card">

      <h2>系統狀態</h2>

      <p v-if="loading">
        正在取得系統狀態...
      </p>

      <p v-else-if="error" class="error">
        {{ error }}
      </p>

      <div v-else-if="systemStatus">

        <p>系統名稱：{{ systemStatus.name }}</p>

        <p>系統版本：{{ systemStatus.version }}</p>

        <p>後端狀態：{{ systemStatus.status }}</p>

        <p>AI 服務：{{ systemStatus.aiProvider }}</p>

        <p>AI 狀態：{{ systemStatus.aiStatus }}</p>

      </div>

      <button
        :disabled="loading"
        @click="loadSystemStatus"
      >
        重新整理狀態
      </button>

    </section>

    <section class="card">

      <h2>專案資訊</h2>

      <p v-if="loadingInfo">
        正在取得專案資訊...
      </p>

      <p v-else-if="errorInfo" class="error">
        {{ errorInfo }}
      </p>

      <div v-else-if="systemInfo">

        <p>專案名稱：{{ systemInfo.project }}</p>

        <p>開發者：{{ systemInfo.developer }}</p>

        <p>專案描述：{{ systemInfo.description }}</p>

        <p>AI 模型服務：{{ systemInfo.modelProvider }}</p>

      </div>

      <button
        :disabled="loadingInfo"
        @click="loadSystemInfo"
      >
        重新整理資訊
      </button>

    </section>

    </div>
  </main>
</template>

<style scoped>
:global(body) { margin: 0; background: #f5f7f6; }
.container {
  max-width: 980px;
  margin: auto;
  padding: clamp(12px, 4vw, 36px);
  color: #182f2b;
  font-family: system-ui, sans-serif;
}
header, h1, nav { display: flex; align-items: center; }
header { gap: 18px; flex-wrap: wrap; justify-content: space-between; margin-bottom: 24px; }
h1 { font-size: 21px; gap: 10px; margin: 0; }
nav { background: #e6ece9; border-radius: 12px; padding: 4px; }
nav button { margin: 0; border: none; background: transparent; color: #48605a; font: inherit;
  font-size: 14px; padding: 10px clamp(8px, 2vw, 18px); border-radius: 9px; }
nav button[aria-pressed=true] { background: white; color: #10594d; font-weight: 700; box-shadow: 0 1px 4px #143d3020; }
.lyrics-card, .card { background: white; }
.container :deep(form > *) { min-width: 0; }

.card {
  padding: 24px;
  border: 1px solid #cccccc;
  border-radius: 12px;
}

.card + .card {
  margin-top: 20px;
}

button {
  padding: 10px 20px;
  margin-top: 16px;
  cursor: pointer;
}

button:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.error {
  color: #dc2626;
}
</style>
