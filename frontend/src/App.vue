
<script setup>
import { ref, onMounted } from 'vue'
import { getSystemStatus, getSystemInfo } from '@/api/systemApi'
import LyricsGenerator from '@/components/LyricsGenerator.vue'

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
  <LyricsGenerator />
  <main class="container">

    <h1>AI Music Studio</h1>
    <p>AI 音樂創作助手</p>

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

  </main>
</template>

<style scoped>
.container {
  max-width: 800px;
  margin: 40px auto;
  padding: 20px;
}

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