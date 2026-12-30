# M10-01 · ABCJS 技術評估與整合契約

2026-12-30，設計基準 bc6417e。M10-02 至 M10-04 已完成轉換 API、快照、SVG 顯示及響應式閱覽，B01–B06 自動化驗收通過。M10-05 已完成本機旋律試聽。

## 1. 選型、版本與授權

- npm 的 latest 與[官方套件資訊](https://raw.githubusercontent.com/paulrosen/abcjs/main/package.json)均為 6.7.3。M10-03 安裝前已重查 npm 版本與授權，精確鎖定 abcjs@6.7.3。本機 npm 預設信任鏈查詢失敗，此次查詢僅在子行程設 NODE_USE_SYSTEM_CA=1 後成功，未停用 TLS。
- [MIT 授權全文](https://github.com/paulrosen/abcjs/blob/main/LICENSE.md)要求散布副本或實質部分時保留著作權與許可聲明。M10-03 核對實際 npm 包並將聲明納入可隨前端發布的第三方授權檔。音色樣本另核對來源、散布權與署名。套件授權不能代替音色授權。
- [前端鎖檔](../frontend/package-lock.json)目前為 Vue 3.5.47、Vite 8.4.3、Pinia 4.1.0、abcjs 6.7.3。[官方起步文件](https://docs.abcjs.net/overview/getting-started)提供模組匯入方式，[renderAbc](https://docs.abcjs.net/visual/overview)接受 DOM 元素並回傳曲目陣列。可透過 Vue template ref 接入，無須 Vue 包裝套件。已在 Vite 開發與正式建置驗證按需載入。
- M09 僅產生文字，ABCJS 提供 ABC 解析、SVG 排版與 Web Audio 合成。採 npm 按需載入可固定版本並避免執行時依賴外部腳本。CDN 接入較快但引入執行時網路依賴。自行排譜需維護記譜與播放語意。後端維持 Java 及原相依。

## 2. M10-02 轉換 API

單次、無狀態的 `POST /api/scores/abc`，送收 application/json。Vite 已代理 /api。只轉換已存在的快照，不呼叫 Ollama、不儲存、不接受任意 ABC 或 HTML。

| 必填欄位 | 格式與意義 |
|---|---|
| request | [M07 旋律請求](M07_MELODY_CONTRACT.md)原物件，含 context、progression、range |
| melody | 同次成功回應的內層 melody 物件，保留原始音名、八度、休止與 steps |
| qpm | JSON 整數 token，1 到 2147483647，沿用 Tempo 正整數範圍。不可缺省、轉型、四捨五入或擷取字串 |

前端送出 `JSON.stringify({ request, melody, qpm })`。不傳 model、warnings、顯示用 label 或其他外層欄位。成功 200 恰有 `schemaVersion`（字串 `1.0.0`）與 `abc`（非空單曲字串，解碼後符合 [M09 換行與終止契約](M09_ABC_CONTRACT.md)）。前端不得 trim 後覆寫原文。原警告仍由既有旋律畫面顯示。

AbcScoreController 接收原始 String，透過 AbcScoreRequestParser 嚴格解析整個樹，拒絕重複鍵、尾隨內容、額外欄位與缺值。先檢查外層形狀、qpm，再將兩個子樹保留數字型別地序列化，交由 AbcScoreService 呼叫 AbcScoreInput.parse 及 AbcConverter.convert。沿用 StrictMusicJson 與 MelodyParser。避免先綁定寬鬆 DTO 造成浮點轉整數或重複鍵消失。回應使用獨立 record，保持 M07 原狀。

| 狀態 | 行為 |
|---|---|
| 400 | 空本文或語法錯誤 INVALID_JSON。外層不符 INVALID_SCHEMA。速度錯誤 INVALID_TEMPO 位於 /qpm。內層沿用 M08 首錯 |
| 415 | 非 JSON 請求由 Spring 拒絕，前端不依賴框架錯誤本文 |
| 422 | UNSUPPORTED_KEY_SIGNATURE 位於 /request/context/key，保留原稿，不自動改調 |
| 500 | 已驗證的時間軸仍不一致或未預期例外，統一回 CONVERSION_FAILED，不回傳部分譜面、堆疊或輸入本文 |

應用錯誤固定 `{code, path, expected, actual}`，比較值無資料為 null。path 為相對完整 POST 的 JSON Pointer，根為空字串。請求錯誤加 /request，旋律錯誤加 /melody，各一次，例如 /request/progression/measures/0/chords/0/bass。依發生的解析階段選前綴，不能只看錯誤碼。AbcScoreInput.parse 多載在兩個解析階段分別傳遞來源，原入口維持原例外。缺漏或非物件的 request、melody 分別指向 /request、/melody。多餘外層欄位指向根。缺少 qpm 也回 INVALID_TEMPO。以下為速度錯誤的回應範例。

```json
{"code":"INVALID_TEMPO","path":"/qpm","expected":null,"actual":null}
```

## 3. M10-03 至 M10-04 · Vue 資料與顯示

1. [readMelody](../frontend/src/api/melodyApi.js) 已額外回傳 snapshot。驗證成功後額外保存同次原始 request 與 melody 深拷貝，與畫面結果一起原子更新。不可從 label 反推音高，也不可挪用使用者後來編輯的 range。[useMelody](../frontend/src/composables/useMelody.js) 取消、晚回或失敗不得替換成功快照。
2. MelodyGenerator 下掛 ScorePanel，接收成功快照。提供可編輯 QPM（建議初值 120，明確送出）與「顯示樂譜」。scoreApi.js 驗證狀態、版本、欄位與單曲文字邊界，useScore.js 管理 AbortController、10 秒轉換逾時及遞增工作編號。異常提供重試，絕不顯示伺服器原文。
3. 更換稿件、調速、取消或卸載時使舊工作失效，同步停止音訊、清除失效譜面。相同快照及速度重試失敗可保留已成功的譜面並標示。生成失敗但舊旋律仍在時，保留與其配對的譜面。每次 await 後核對工作編號，含套件載入、排譜、音色與播放完成回呼。
4. ScoreView 接收 abc 與 revision，掛載後用 template ref 提供專屬空容器。以延遲匯入取得 abcjs，呼叫 renderAbc，限一首且須有 SVG。空陣列、多曲、例外或解析警告先阻止播放並提供可理解錯誤。DOM 由 ABCJS 管理，避免 v-html。曲目物件保留在本機 shallowRef，透過 ready 或 error 事件通知父層，不寫入 Pinia 持久資料。
5. 依[排版選項](https://docs.abcjs.net/visual/render-abc-options)採 responsive resize。若窄螢幕字太小，使用譜面局部橫向捲動與最小寬度，頁面本身不得溢出。卸載後清空容器與監聽器。保留文字版事件、鍵盤可用按鈕、可讀標籤及 aria-live 狀態。

## 4. M10-05 · 播放控制

依 [ABCJS 合成介面](https://docs.abcjs.net/audio/synthesized-sound)與 [MDN 自動播放限制](https://developer.mozilla.org/en-US/docs/Web/Media/Guides/Autoplay)，只在使用者按播放後啟動音訊，排譜成功時不自動播放。

- useScorePlayback 在播放手勢內建立或恢復 AudioContext。取得 tune.setUpAudio({ chordsOff: true }) 的事件，以同一份轉換 QPM 將全音符比例乘以 240 ÷ QPM 得到秒數。和弦僅顯示。
- 準備中避免重複初始化，可停止。播放中可 pause，暫停後 resume，stop 回到起點，自然結束回就緒。停止、換稿及卸載時使舊回呼失效，停止已建立的來源，卸載時關閉自行建立的音訊環境。不能中止的載入完成後不得開始舊播放。
- 採 ADR-073 本機合成，無第三方樣本。音訊被封鎖、恢復超過 12 秒或合成失敗時保留譜面並提示重試。
- 播放前由原始格數估算秒數，總 steps × 15 ÷ QPM。極慢速度可能需要過大音訊緩衝，超過 120 秒時只排譜並提示調速。這是前端資源限制，不更改 Java 轉換範圍。

## 5. M10 驗收矩陣

| 案例 | 驗收方法及預期 |
|---|---|
| B01 | MockMvc 檢查成功、版本、逐字比對 M09 輸出與零次模型呼叫 |
| B02 | 空白、重複鍵、尾隨、額外欄位、非 JSON、浮點與越界速度分別驗 400 或 415 |
| B03 | 同碼不同來源、非法低音、缺拍、調號限制及內部例外，驗路徑、422、500 與無原文洩漏 |
| B04 | Node 驗證成功快照、欄位變更、取消、逾時、舊回應晚到及未知版本，不混用稿件 |
| B05 | npm 鎖版、授權檔、Vite 開發與正式建置各跑真實 renderAbc，確認單一 SVG 譜面、無重複掛載 |
| B06 | 390 與 1280 像素、縮放、鍵盤導覽、換頁重返、解析失敗及無障礙狀態 |
| B07 | 以 M09 樣本比對八拍號、30 調性、跨八度、升降還原、轉位及休止上的標籤，記錄解析警告 |
| B08 | 核對播放事件與原始 MIDI、起點及格數。跨和弦延音只起音一次，相鄰同音分開，休止無起音，無額外和弦聲部 |
| B09 | 6/8、120 QPM 每小節應為 1.5 秒。核對合成事件的音樂時間，勿把音色尾韻或載入延遲計入拍長 |
| B10 | 手勢啟動、暫停、續播、停止、自然結束、連點、換稿與卸載，確認無殘音與晚到自動播放 |
| B11 | 無音訊能力、封鎖、慢速長稿、離線、缺音色及載入失敗仍可閱譜，核對網路無未核准外連 |
| B12 | 完整後端、Node、正式建置、模擬瀏覽器與真實前後端串接分列結果。以實機聽測補充自動化，未測項目另列 |

[AbcScoreApiTest](../backend/src/test/java/com/aimusic/backend/abc/AbcScoreApiTest.java) 的 25 項測試已通過。B01 逐字比對 M09 結果與速度上下界。B02 檢查嚴格 JSON、速度及 415。B03 確認同碼不同來源、保留比較值、422 與 500。一般請求使用 Spring 上下文的 MockMvc，替換 OllamaClient 並核對零次互動。500 另以獨立 MockMvc 注入服務例外。B12 結果如下。

### M10-07 · B12 驗收紀錄（2026-12-30）

| 範圍 | 結果 |
|---|---|
| B01–B03 | 暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過，零失敗與錯誤 |
| B04、B07–B11 | frontend 執行 node --test，34/34 通過，含 42 組音樂樣本 |
| B05–B11 | npm.cmd run build 成功。check-lyrics-recovery.mjs 的模擬 API 測試在 dist、Vite 各 390 與 1280 像素通過 |
| B12 | Edge、Vite、Spring Boot 4.2.0、Ollama qwen3:4b-instruct 單次真實流程通過 |

重現時啟動本機 Ollama 與 8080 後端，在 frontend 執行 node scripts/check-live-chords.mjs --scores。此命令會發出真實生成請求。測試讀取回應副本，不儲存作品。歌詞 5532 ms、和弦 20311 ms、旋律 2397 ms、轉譜 66 ms，均為 HTTP 200。歌詞獨立生成並於返頁核對。C 大調 4/4 一小節、音域 MIDI 60–72，核對旋律快照、120 QPM、SVG、播放與自然結束。按下播放至就緒 3006 ms，含啟動與介面輪詢，譜面時長 2 秒。

無頭 Edge 使用合成點擊並放寬自動播放限制。未測預設政策、實機聽感、整機離線或 dist 對真實後端。單次結果不代表模型成功率。驗收後主動停止暫存 Java 行程，spring-boot:run 隨之回傳 1，先前 clean test 已成功。

### M10-06 · B07–B11 自動化證據

在 frontend 執行 node --test，然後依 B05 執行建置與兩種 Edge 腳本。[共享樣本](../frontend/scripts/scoreCases.mjs) 依 M09 測試規則組成，沒有即時呼叫 Java。

- B07 共 42 例，含 30 調性、八拍號及四組變音、跨八度、延音和休止。ABCJS 解析零警告。Edge 配合目前速度欄位更新 Q，核對 SVG 路徑和 Dm/F 轉位文字，包含休止上的標籤。
- B08、B09 對照所有聲部的 MIDI、起點、時值和總格數，並核對單音 PCM 週期與休止靜音。6/8、120 QPM 每小節 1.5 秒。其他案例含 93、96 QPM。
- B10 瀏覽器以合成點擊和放寬手勢政策測操作。Node 模擬音源、自然結束、連點、切頁、換稿、停止和卸載，檢查來源斷開與舊工作失效。
- B11 Edge 移除 AudioContext 後仍可閱譜，恢復後封鎖 fetch 和 XHR 再試聽，期間零呼叫，新增資源紀錄無跨源。僅涵蓋載入後的播放。Node 模擬拒絕、逾時、緩衝配置失敗和超長稿。本機合成無音色檔，缺檔案例不適用。

### M10-04 · B06 驗收證據

[Edge 回歸腳本](../frontend/scripts/check-lyrics-recovery.mjs) 沿用 B05 兩種啟動方式。Vite 與正式建置各跑 390、1280 像素。以八小節模擬回應檢查 SVG 寬度、放大至 200%、局部水平與垂直捲動、頁面無水平溢出、比例重設與換頁返回同一 SVG。核對速度欄位錯誤描述、忙碌狀態、取消及焦點恢復。注入格式錯誤與模擬無 SVG 的渲染失敗，重試成功。

鍵盤檢查使用程式聚焦與合成的 ArrowRight、Home、End 事件。未實測實體鍵盤 Tab 全路徑、瀏覽器原生縮放、螢幕閱讀器、觸控手勢或真實後端。此處的 200% 指譜面控制項。

### M10-03 驗收證據

- B04。[旋律測試](../frontend/test/melody.test.js)與[樂譜測試](../frontend/test/score.test.js)覆蓋深拷貝、調速、取消、逾時、卸載、晚回、錯誤訊息及版本拒絕。scoreApi 僅接受 M09 固定格式，未來擴充標題或其他欄位須同步修訂。
- B05。在 frontend 執行 `npm.cmd run build` 後，分別執行 `node scripts/check-lyrics-recovery.mjs` 及加上 `--dev` 的版本。Edge 在 390 與 1280 像素皆以真實 ABCJS 渲染模擬 API 樣本。檢查單一 SVG、重繪、無效回應保留舊譜、調速與換稿取消。未核對實際後端連線、視覺細節、播放或音色。
- [授權檔](../frontend/public/abcjs-LICENSE.txt)由安裝包 LICENSE.md 複製。建置後比對 dist/abcjs-LICENSE.txt 與套件原檔的 SHA-256 一致。更新套件時同步檢查。Vite 提示獨立 ABCJS 分包 509.25 kB，gzip 149.39 kB。保留按需載入及預設警告門檻。開發版根路徑有既存 Vue Router 空路由警告。
