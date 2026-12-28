# 系統架構

## 現行歌詞流程

1. Vue 3 的 LyricsGenerator.vue 用 ref 管理表單與結果。送出時鎖定按鈕並清空舊結果，失敗時舊歌詞無法復原。
2. frontend/src/api/lyricsApi.js 使用 fetch 呼叫 POST /api/lyrics/generate。開發時 Vite 在 5173 將 /api 轉送至 8080。正式部署須另設轉送。
3. Spring 反序列化時由 LyricsRequest 的精簡建構子去除首尾空白。四欄必填，theme、genre、mood 分別最多 200、50、100 個 Unicode 碼點。language 僅接受繁體中文、English、日本語（區分大小寫）。建構失敗回傳 400，不進入 LyricsController。Vue 也會提示主題與情緒超長。
4. LyricsService 呼叫 LyricsPromptBuilder.build(request) 取得 GenerationPrompt。system 保存固定角色與規則，user 保存主題、曲風、情緒及歌曲語言。現有華語角色及每句字數規則仍套用於英文和日文。
5. OllamaClient 將 GenerationPrompt.system 映射到 system、user 映射到 prompt，加上 model 和 stream=false。透過 OllamaConfig 建立的 RestClient 向 localhost:11434 的 POST /api/generate 送出 JSON。預設 qwen3:4b-instruct，連線逾時 5 秒，讀取逾時 180 秒。
6. Client 檢查回應存在、done 為真且 response 非空白。Service 轉成 LyricsResponse（model、lyrics）。Controller 將 RestClientException 和 IllegalStateException 映射為 502。尚無歌詞內容驗證。

App.vue 載入時呼叫 GET /api/system/status 和 GET /api/system/info。兩者均為固定值，aiStatus 固定為 NOT_CONNECTED。Pinia 與 Router 已註冊，路由表為空，只有範例 counter store。歌曲尚無持久化。

## 相依基準（9380ea3）

- backend/pom.xml 使用 Java 21、Spring Boot 4.2.0，包含 Web、DevTools、Test 及 Maven Plugin。Wrapper 指定 Maven 3.10.2。
- frontend/package-lock.json 鎖定 Vue 3.5.47、Pinia 4.1.0、Vue Router 5.7.1、Vite 8.4.3、plugin-vue 6.1.1、vite-plugin-vue-devtools 8.2.1。
- 模型及位址見 backend/src/main/resources/application.properties。覆寫方式見[啟動說明](../README.md)。

## 規劃邊界

M03 後續將調整多語規則及生成參數。M04 再加入結構化輸出。PostgreSQL、ABCJS、ABC 與 MIDI 尚未整合。
