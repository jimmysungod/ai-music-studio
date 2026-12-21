# AI Music Studio

Vue 3 歌詞創作工具。前端透過 Vite 將 /api 轉送至 Spring Boot，後端再呼叫本機 Ollama 生成歌詞。

## 本機啟動

準備 JDK 21、Node.js（^22.18.0 或 >=24.12.0）、npm 和 Ollama。以下 PowerShell 指令都從專案根目錄開始，各服務請使用獨立終端機。

1. 啟動 Ollama。若桌面版已在執行，可跳過 ollama serve。用 ollama list 確認模型已安裝，缺少時執行 ollama pull qwen3:4b-instruct。
2. 啟動後端（預設連接埠 8080）。

   ~~~powershell
   Set-Location backend
   .\mvnw.cmd spring-boot:run
   ~~~

3. 啟動前端並開啟 http://localhost:5173 。

   ~~~powershell
   Set-Location frontend
   npm ci
   npm run dev
   ~~~

## 設定與驗證

預設模型與服務位址見 backend/src/main/resources/application.properties。需要覆寫時，參考 .env.example，在啟動後端的終端機設定環境變數，例如 `$env:OLLAMA_MODEL = '已安裝的模型名稱'`。專案不會自動載入根目錄的 .env。請勿將金鑰放在前端或範例檔。

在畫面輸入主題並生成歌詞，可驗證 POST /api/lyrics/generate 的完整流程。GET /api/system/status 和 GET /api/system/info 目前回傳固定資料，無法確認模型是否可用。

## 測試與建置

在 backend 執行 `.\mvnw.cmd clean test`，在已安裝相依套件的 frontend 執行 `npm run build`。後端目前只測試 Spring Context 載入。正式部署時需另外設定 /api 轉送。
