# AI Music Studio

顯示五線譜後可縮放至 75%–200%，或按「重設比例」回到 100%。長譜可在閱覽區內捲動。按 Tab 聚焦譜面後，用方向鍵移動，Home 回到開頭，End 跳到末段。縮放不改變速度或重新生成作品。

[M10 五線譜](docs/M10_ABCJS_CONTRACT.md) 已接入 abcjs 6.7.3。於「和弦與旋律」生成旋律後，設定 QPM 並按「顯示樂譜」。前端將成功快照與速度送至 `POST /api/scores/abc`，按需載入 ABCJS 顯示 SVG。轉換不呼叫 Ollama。按「播放」可用本機正弦波試聽單聲部旋律，支援暫停、繼續及停止。超過 120 秒請提高 QPM 後重新顯示。離開頁籤即停止。

[M09 ABC 轉換](docs/M09_ABC_CONTRACT.md)可將已驗證的和弦、旋律與速度轉為整曲 ABC 文字。[Java 使用方式與離線驗收](docs/M09_ACCEPTANCE.md)涵蓋 A01–A12。

[M08 離線驗收報告](docs/M08_ACCEPTANCE.md)記錄 V01–V12、前後端測試、模擬 API 瀏覽器回歸及略過項目。12 個驗收案例均通過。

M08-06 已加入內部旋律音名拼寫建議。建議保留相同 MIDI 音高，不改寫原稿，v1 API 與畫面仍只顯示既有警告。

[M08 音樂驗證契約](docs/M08_VALIDATION_CONTRACT.md)已實作共用診斷、位置、驗證結果與 v1 映射。和弦及旋律共用小節計數與容量規則。旋律通過音高、音域、時值及全段休止檢查後，才提供調性及和聲提示。

[旋律調性比較](docs/M07_MELODY_KEY_STUDY.md)記錄五個大調的 25 次本機推論、警告率與重跑方式。

[同音異名提示對照](docs/M07_TONE_ALIASES.md)記錄 50 次 A/B 推論。正式提示維持 1.2.0。

[等音替換實驗](docs/M07_TONE_REPLACEMENT.md)比較 Db、Gb 大調的 32 筆結果。替換只在測試中啟用。

和弦到旋律已通過[兩輪瀏覽器實機驗收](docs/M07_BROWSER_ACCEPTANCE.md)。啟動本機後端及 Ollama，保留 5173 埠，在 frontend 執行 `node scripts/check-live-chords.mjs --melodies` 可重跑。

M07 已提供 `POST /api/melodies/generate`。請參閱[旋律請求範例與回應契約](docs/M07_MELODY_CONTRACT.md)。在 backend 執行 `mvn "-Dtest=MelodyContractExamplesTest,MelodyParserTest,MelodyPromptBuilderTest,MelodyGenerationServiceTest,MelodyApiTest" test` 可離線驗證。[本機模型驗收](docs/M07_LIVE_MELODIES.md)已通過兩輪複驗。模板 1.2.0 每小節提供四種對齊和弦的節奏，每組含 2 至 4 個事件。

和弦模板 1.2.0 提供調內三和弦與低音候選。查看[三版提示比較及複驗結果](docs/M06_CHORD_QUALITY.md)。

和弦功能已完成[兩輪瀏覽器端到端驗收](docs/M06_BROWSER_ACCEPTANCE.md)。本機後端與 Ollama 啟動後，可在 frontend 執行 `node scripts/check-live-chords.mjs` 重新驗收。腳本自行啟動 Vite，需保留 5173 埠。

首頁預設開啟歌詞創作。切換到「和弦與旋律」，選擇主音、調式、拍號和 1 至 8 小節，按「生成和弦」。每個小節會顯示和弦符號、轉位與時值，調外音以文字標記。

在和弦稿下方設定 MIDI 音域（預設 60 到 72，即 C4 到 C5），按「生成旋律」。每格代表十六分音符，提示標在對應事件旁。改動和弦表單不會改寫目前的稿件。新和弦生成成功時會清除舊旋律。切換工作區會保留草稿，重新整理後會清除。「系統資訊」可查看狀態與專案資料。

M06 的 `POST /api/chords/generate` 接受 JSON 調性、拍號與小節數。請參閱[請求範例及錯誤契約](docs/M06_CHORD_CONTRACT.md)。[本機 Qwen3 兩輪複驗](docs/M06_LIVE_CHORDS.md)通過，部分結果含調外和弦警告。

M05 已通過[音高、時值、音樂事件、拍號、單聲部小節、調性、三和弦與速度模型驗收](docs/M05_MUSIC_DOMAIN.md)。在 backend 執行 `mvn "-Dtest=PitchTest,PitchClassTest,NoteDurationTest,MusicalEventTest,TimeSignatureTest,MeasureTest,MusicalKeyTest,ChordTest,TempoTest,MusicDomainAcceptanceTest" test` 可驗證音樂領域模型。

M04 已完成[三語瀏覽器與新舊 API 驗收](docs/M04_ACCEPTANCE.md)。歌詞品質限制與未測範圍見報告。

「歌詞格式」預設為純文字。選擇「結構化」後按「生成歌詞」，可分開檢視歌名與五段歌詞。段落標題依送出時的歌曲語言顯示。切換格式、取消或失敗會保留上次結果，重新整理頁面會清除。詳見[結構化歌詞 API](docs/M04_LYRICS_CONTRACT.md)與[三語實機報告](docs/M04_LIVE_REPORT.md)。

Vue 3 歌詞創作工具。前端透過 Vite 將 /api 轉送至 Spring Boot，後端再呼叫本機 Ollama 生成歌詞。

目前可從表單指定主題、曲風、情緒，選擇繁體中文、英文或日文。生成品質仍需人工確認。和弦、旋律、樂譜、歌曲儲存與 MIDI 匯出列入 V1 後續規劃。

## 專案文件

M03 已完成功能驗收，詳見[逐項驗收、品質限制及 M04 前置決策](docs/M03_ACCEPTANCE.md)。

### 參數、異常與恢復測試

在 backend 執行 `.\mvnw.cmd test "-Dtest=LyricsTransportTest,LyricsApiTest"`。測試只使用本機模擬服務，會驗證連線失敗、讀取逾時、錯誤狀態、無效回應與後續成功請求。測試專用讀取逾時為 500 毫秒，正式值仍為 180 秒。

在 frontend 執行以下指令。最後一項用無頭 Edge 載入 dist 並模擬 fetch，檢查 64 種參數組合、四種模式、重設、取消與恢復。若 Edge 位於其他路徑，可指定環境變數 EDGE_PATH。測試使用暫存設定檔，將前端 200 秒計時器加速為 50 毫秒，不會中斷本機 Ollama。

```powershell
node --test
npm.cmd run build
node scripts/check-lyrics-recovery.mjs
```

### 文件索引

- 執行九組固定歌詞案例，請讀[三語評估指南](docs/LYRICS_EVALUATION.md)並複製[評分表](docs/LYRICS_SCORECARD.csv)。

- 了解產品範圍與開發順序，請讀[產品規格](docs/PRODUCT_SPEC.md)和[路線圖](docs/ROADMAP.md)。
- 接手工作前，請讀[開發規範](AGENTS.md)、[最新進度](docs/PROGRESS.md)和[任務清單](docs/TASKS.md)。
- 查詢 API、模組分工及設計理由，請讀[系統架構](docs/ARCHITECTURE.md)和[技術決策](docs/DECISIONS.md)。
- 課程重點與練習收錄在[學習紀錄](docs/LEARNING_LOG.md)。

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

若要單獨驗證六項參數的 64 種有無組合，在 backend 執行 `.\mvnw.cmd test "-Dtest=LyricsApiTest#verifiesOptionCombinations"`。這組測試會啟動本機 Spring Boot 和模擬 Ollama HTTP 服務，無須載入模型。完整 LyricsApiTest 另含型別、範圍、錯誤與恢復測試。

POST `/api/lyrics/generate` 可在原四欄之外任意組合下列選填參數。省略或 null 沿用模型設定。字串、越界值及整數欄位的小數格式（包含 5.0）回傳 400。Vue 初始只送出四個必填欄位，進階設定會附加已填的參數，收合後仍生效。

| 參數 | JSON 格式與範圍 |
|---|---|
| temperature | 數字，0 至 2 |
| topK | 整數，1 至 100 |
| topP | 數字，大於 0 且不超過 1 |
| seed | 整數，0 至 2147483647。0 會明確送出，省略時不傳種子 |
| numPredict | 整數，1 至 1024，限制生成 Token 數 |
| numCtx | 整數，1024 至 16384，要求模型使用的上下文視窗容量 |

~~~json
{"theme":"雨後的希望","genre":"流行音樂","mood":"溫暖、充滿盼望","language":"繁體中文","temperature":1.0,"topK":20,"topP":0.5,"seed":42,"numPredict":256,"numCtx":4096}
~~~

指定 numPredict、numCtx 任一欄或模型回報 length 時，回應在 model、lyrics 外附加 generation，包含 doneReason、truncated、evalCount、evalDurationNs、tokensPerSecond、promptEvalCount、promptEvalDurationNs 與 loadDurationNs。時間欄位以奈秒計。缺少資料時對應指標可能為 null。截斷時仍回傳非空白片段，Vue 會提示歌詞可能不完整。

歌詞生成成功時，可在瀏覽器 Network 的回應標頭查看 `X-Lyrics-Template-Id` 和 `X-Lyrics-Template-Version`。例如 `lyrics-zh-Hant` 搭配 `1.0.0`。既有 JSON 格式不變。

LiveLyricsTest 的 LIVE 行會列出 ID@版本。六項參數實驗新產生的樣本會在同一實驗目錄的 `metadata/<完整樣本檔名>.json` 保存 id 和 version。保留樣本時請一併複製 metadata，重跑會覆寫同名檔案，clean 會清除 target。舊樣本若缺版本紀錄，應標記為未知。

在 backend 的新 PowerShell 終端機重跑視窗實驗，需本機 Ollama、qwen3:4b-instruct 和可執行的 nvidia-smi。由 1024 至 16384 各跑兩次，可能重新載入模型。結果寫入 target/context-study，重跑覆寫同名檔案，clean 會清除。顯卡 0 和全系統 RAM 在生成結束後取樣。若 Ollama 已載入較大的視窗，請以 actual 欄解讀結果。

~~~powershell
$env:RUN_CONTEXT_STUDY = 'true'
try {
    .\mvnw.cmd test "-Dtest=LiveContextTest"
    if ($LASTEXITCODE -eq 0) { node scripts/analyze-context.mjs }
} finally { Remove-Item Env:RUN_CONTEXT_STUDY }
~~~

在 backend 的新 PowerShell 終端機重跑長度實驗。暖機後透過歌詞 API 生成 18 份 JSON，存入 target/num-predict-study。重跑會覆寫同名樣本，clean 會清除。

~~~powershell
$env:RUN_NUM_PREDICT_STUDY = 'true'
try {
    .\mvnw.cmd test "-Dtest=LiveNumPredictTest"
    if ($LASTEXITCODE -eq 0) { node scripts/analyze-num-predict.mjs }
} finally { Remove-Item Env:RUN_NUM_PREDICT_STUDY }
~~~

要重跑[溫度實驗](docs/PROGRESS.md)，請在 backend 的新 PowerShell 終端機使用下列指令。測試直接透過 OllamaClient 進行一次暖機及 15 次本機生成。樣本存放於 target/temperature-study，檔名為溫度與種子。重跑會覆寫同名樣本，clean 會清除樣本。

~~~powershell
$env:RUN_TEMPERATURE_STUDY = 'true'
try { .\mvnw.cmd test "-Dtest=LiveTemperatureTest" }
finally { Remove-Item Env:RUN_TEMPERATURE_STUDY }
~~~

要重跑 Top-K 實驗，在 backend 的新 PowerShell 終端機執行下列指令。暖機後產生 15 份繁中樣本，存入 target/top-k-study。重跑會覆寫同名樣本，clean 會清除。統計腳本使用 Node 內建中文分詞，僅適用本組段落標題。

~~~powershell
$env:RUN_TOP_K_STUDY = 'true'
try {
    .\mvnw.cmd test "-Dtest=LiveTopKTest"
    if ($LASTEXITCODE -eq 0) { node scripts/analyze-top-k.mjs }
} finally { Remove-Item Env:RUN_TOP_K_STUDY }
~~~

Top-P 實驗同樣在 backend 執行，暖機後生成 15 份樣本，存於 target/top-p-study。重跑會覆寫同名檔案，clean 會清除。兩項實驗共用 analyze-sampling.mjs。

~~~powershell
$env:RUN_TOP_P_STUDY = 'true'
try {
    .\mvnw.cmd test "-Dtest=LiveTopPTest"
    if ($LASTEXITCODE -eq 0) { node scripts/analyze-top-p.mjs }
} finally { Remove-Item Env:RUN_TOP_P_STUDY }
~~~

在 backend 的新 PowerShell 終端機重跑 Seed 實驗。測試透過本機歌詞 API 送出 15 筆請求，印出各組不同文本數，將歌詞寫入 target/seed-study。重跑會覆寫同名檔案，clean 會清除。實驗條件見[進度](docs/PROGRESS.md)。

~~~powershell
$env:RUN_SEED_STUDY = 'true'
try { .\mvnw.cmd test "-Dtest=LiveSeedTest" }
finally { Remove-Item Env:RUN_SEED_STUDY }
~~~

只修改歌詞提示詞時，可先在 backend 執行 `.\mvnw.cmd test "-Dtest=LyricsPromptBuilderTest,LyricsPromptTemplateTest"`。這兩組測試檢查三語規則、輸入隔離、識別碼及未知模板處理，不啟動 Spring 或 Ollama。

完整提示詞基準檔位於 `backend/src/test/resources/prompts/<模板 ID>/<版本>.txt`。測試以固定輸入比對 system 和 user 全文，僅統一檔案的 CRLF 與 LF。遇到差異時先檢查是否意外改動。若確定要更新模板，依 ADR-023 調版，保留舊檔並新增審閱過的新版本基準，同步更新 Builder 與 API 測試的預期版本。

在 backend 執行 `.\mvnw.cmd clean test`，預設檢查 Spring Context 與歌詞 API，使用本機模擬服務，不需要啟動 Ollama。在已安裝相依套件的 frontend 執行 `npm run build`。正式部署時需另外設定 /api 轉送。

如需實測三語生成，先確認本機 Ollama 已有 qwen3:4b-instruct，再於 backend 的新 PowerShell 終端機執行以下指令。測試會呼叫模型三次，完整輸出可在 target/surefire-reports 的 LiveLyricsTest XML 以 UTF-8 閱讀，下次 clean 會清除報告。

~~~powershell
$env:RUN_LIVE_LYRICS = 'true'
try { .\mvnw.cmd test "-Dtest=LiveLyricsTest" }
finally { Remove-Item Env:RUN_LIVE_LYRICS }
~~~
