# M04 最終驗收 · Structured Output 與 JSON Schema

2026-12-28 · 驗收基準 bba65a7 · Windows 11、無頭 Edge、Vue 3、Spring Boot、Ollama qwen3:4b-instruct

**結論**　M04 八項功能任務完成。使用者可在同一頁切換格式，三語結構化結果均能顯示。歌詞句長與可唱性仍需獨立評估。本次未發布版本。

## 本次實機瀏覽器驗收

以暫時的本機 Spring Boot 和 Vite 隔離既有服務，連到 127.0.0.1:11434。在同一個 Edge 工作階段確認初始格式為純文字，再依表格順序操作。使用「雨後的希望」、流行音樂、溫暖、充滿盼望，選平衡模式，手動填入 Seed 42、Num Predict 512、Num Context 4096。確認送出的 temperature 0.7、topK 20、topP 0.8 與其餘三個值。

| 語言與格式 | HTTP | 模板識別碼 | 輸出 Token | 畫面核對 |
|---|---:|---|---:|---|
| 繁體中文結構化 | 200 | lyrics-structured | 293 | 主歌一、副歌、主歌二、副歌、橋段 |
| 日本語結構化 | 200 | lyrics-structured | 331 | Aメロ1、サビ、Aメロ2、サビ、Cメロ |
| English 結構化 | 200 | lyrics-structured | 325 | Verse 1、Chorus、Verse 2、Chorus、Bridge |
| English 純文字 | 200 | lyrics-en | 212 | 分段元件消失，歌詞與 API 字串去除首尾空白後相同 |

四次均核對模型與未截斷旗標。前三次核對 Schema 1.0.0、歌名、段落標題和全部二十行 DOM 文字。臨時腳本觀察真實 fetch 回應，未替換模型結果。下列自動回歸使用模擬資料，可在無模型環境重跑。

## 任務與證據

| 任務 | 驗收依據 |
|---|---|
| M04-01 | [契約](M04_LYRICS_CONTRACT.md) 與 [v1 Schema](../backend/src/main/resources/schema/lyrics-v1.schema.json) 明定資料形狀、段落與失敗處理 |
| M04-02 | StructuredLyricsContractTest 沿用三語樣本及分層反例 |
| M04-03 | 同組 37 項測試通過，覆蓋嚴格解析、Schema、語意、原文保留與不可變性 |
| M04-04 | StructuredLyricsServiceTest 11 項通過，包含 format、選項、截斷、逾時和恢復 |
| M04-05 | LyricsApiTest 165 項通過，涵蓋新舊 API、400、502、模板標頭及失敗後重試 |
| M04-06 | [九例實機報告](M04_LIVE_REPORT.md) 的原批次重新讀取，9/9 為 200 且 PASS，繁中 13/60 行達標。本次未重新生成該批次 |
| M04-07 | 前端 API 11 項通過，Edge 模擬涵蓋三語、64 種純文字選填組合、預設模式、重設、失敗保留、取消、逾時、重試及跨格式遲到回應 |
| M04-08 | 本次四次真實端到端驗證及完整基準檢查通過 |

## 重跑與範圍

- 在含 backend 和 docs 的乾淨副本執行 backend 下的 `mvn clean test`，共 288 項，275 通過、13 跳過、0 失敗或錯誤。上表後端分項已包含在總數。原工作區 target 的實驗批次保留。
- 在根目錄執行 `node --test backend/scripts/lyrics-performance.test.mjs frontend/test/lyricsApi.test.js`，共 14 項通過，含 3 項效能分析測試。
- 在 frontend 先執行 `npm run build`，再執行 `node scripts/check-lyrics-recovery.mjs`，均通過。瀏覽器模擬採縮短計時，未實際等候 200 秒。
- 未中斷真實 Ollama，未測其他瀏覽器、多人併發、部署、語言辨識、音節、日文拍數或人工可唱性。首頁仍出現既有 Vue Router 空路由警告，系統頁固定狀態不能作模型健康檢查。取消僅停止等待，重新整理會清除作品。

## 版本與 M05 準備度

M04-01 至 M04-07 的本機提交依序為 f8c0b08、24ec90a、295fe0a、3adb9fd、c0614be、0db9c72、bba65a7。驗收分支 test/m04-acceptance 由 bba65a7 建立。核對時本機與遠端 main 均為 9380ea3。未合併、推送、建立標籤或部署。

已具備穩定的歌名、段落與行序，可開始討論 M05 的音樂資料模型。現有歌詞沒有音高、時值或音符對齊資訊。建議先定義音高、休止符、時值與拍號的表示方式及小節驗收例，再決定歌詞如何對齊音符。此提案尚未實作。
