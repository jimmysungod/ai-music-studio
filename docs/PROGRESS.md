# 開發進度

## 2026-12-30 · M10-07 · B12 跨層回歸

擴充 check-live-chords.mjs 的 --scores 模式。本機 Edge、Vue、Spring Boot 4.2.0 與 Ollama qwen3:4b-instruct 真實串接一次通過，驗收後停止暫存後端。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過。Node 34/34、正式建置及四組模擬瀏覽器通過。既有分包大小與根路由警告仍在。詳見 [B12 證據](M10_ABCJS_CONTRACT.md)。實機聽測、預設手勢政策及正式版對真實服務未測。M10 自動化與串接範圍可結案，下一步提案 M11-01。

## 2026-12-30 · M10-06 · B07–B11 自動化驗證

新增 42 組共享樣本與播放異常測試，產品程式未變更。Node 34/34，Vite 建置成功。修正腳本變數重名、舊速度欄位引用及初次失敗測試順序後，Edge 模擬 API 在 dist、Vite 各 390 與 1280 像素通過。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過。既有分包與路由警告仍在。未驗真實串接、Ollama、實機聽感、預設手勢政策或整機斷網。下一步提案 M10-07 執行 B12。

## 2026-12-30 · M10-05 · 本機旋律播放

完成播放、暫停、繼續、停止及舊工作失效。Node 30/30，Vite 建置成功。Edge 模擬 API，測試設定允許合成點擊啟動音訊，dist 與 Vite 各 390、1280 像素通過。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過。既有 ABCJS 分包大小與根路由警告仍在。未測真實後端與 Ollama 串接、預設手勢政策、實機聽感和完整離線網路稽核。下一步提案 M10-06 驗收 B07–B11。

## 2026-12-30 · M10-04 · 響應式排譜

ScoreView 新增局部縮放及捲動，ScorePanel 補上焦點、狀態與錯誤描述。B06 在 Edge 的 Vite 與 dist、390 與 1280 像素四組皆通過。Node 27/27，正式建置成功。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過，無失敗或錯誤。沿用模擬 API，未驗真實串接、Ollama、實體手機、螢幕閱讀器與播放。既有分包與路由警告仍在。下一步提案 M10-05 評估音色與播放控制。

## 2026-12-30 · M10-03 · 基本五線譜

鎖定 abcjs 6.7.3，完成 [B04–B05](M10_ABCJS_CONTRACT.md)。Node 27/27，正式建置成功，授權檔雜湊相同。Vite 與 dist 在無頭 Edge 390、1280 皆通過模擬 API 與真實 SVG 測試。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過、零失敗與錯誤。分包大小與空路由警告詳見契約。未驗證真實前後端連線、Ollama 或播放。下一步提案 M10-04 驗證排版、鍵盤及錯誤復原。

## 2026-12-30 · M10-02 · ABC 轉換 API

新增 POST /api/scores/abc，重用 M09 轉換器。B01–B03 的 MockMvc 測試 25/25 通過。暫存副本 mvn -o clean test 共 755 項，739 通過、16 略過、零失敗與錯誤。前端 node --test 21/21，npm.cmd run build 成功。未跑真實 HTTP 連線、Ollama、瀏覽器或 ABCJS。M10-03 前端快照與套件整合待核准。

## 2026-12-30 · M10-01 · ABCJS 技術評估

完成[M10 設計與 B01–B12 規劃](M10_ABCJS_CONTRACT.md)。npm 唯讀查詢以本次行程的 Windows 系統憑證核對 6.7.3、MIT。未安裝套件。既有基準於暫存副本 mvn -o clean test 共 730 項，714 通過、16 略過、零失敗與錯誤。node --test 21/21，npm.cmd run build 成功。未跑 B01–B12、瀏覽器、真實 Ollama、ABCJS 載入或音訊。M10-02 轉換 API 待核准。

## 2026-12-30 · M09-05 · 整曲輸出與驗收

完成 AbcConverter 與 [A01–A12 離線驗收](M09_ACCEPTANCE.md)。新增 15 項整曲測試，ABC 共 81 項全過。暫存副本 mvn -o clean test 共 730 項，714 通過、16 略過、零失敗與錯誤。前端 node --test 21/21、npm.cmd run build 及無頭 Edge 模擬 API 回歸 390、1280 像素均通過。未跑真實 Ollama、外部整曲解析、ABCJS 排譜或播放。M10-01 仍為提案。

## 2026-12-30 · M09-04 · 時間軸與單小節輸出

完成 AbcTimeline、AbcChordWriter、AbcMeasureWriter 與音名解析共用。暫存副本 mvn -o clean test 共 715 項，699 通過、16 略過，零失敗與錯誤。新增 AbcTimelineTest 22 項通過，ABC 合計 66 項通過。前端 node --test 21/21 通過，npm.cmd run build 成功。未跑真實 Ollama、瀏覽器、整曲 ABC 解析或播放。下一步提案為 M09-05 整曲組裝及 A01–A12 離線驗收。

## 2026-12-30 · M09-03 · 音高、書寫八度與臨時記號

新增 AbcPitchWriter 與 AbcKeySignature.accidentalFor。暫存副本 mvn -o clean test 共 693 項，677 通過、16 略過、零失敗與錯誤。A04、A05 新增 13 項及表頭 31 項全過。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama、瀏覽器、完整 ABC 解析或播放。下一步提案 M09-04 處理時間軸、休止、連結線與和弦標籤。

## 2026-12-30 · M09-02 · ABC 輸入與表頭

完成不可變快照、轉換例外、調號查表與六行表頭。暫存副本 mvn -o clean test 共 680 項，664 通過、16 略過、零失敗與錯誤。新增 AbcHeaderWriterTest 31 項全過。前端 node --test 21/21，npm.cmd run build 成功。未跑真實 Ollama、瀏覽器、ABC 解析或播放。下一步提案 M09-03 為音高、書寫八度與臨時記號。

## 2026-12-30 · M09-01 · ABC 轉換契約

完成[模型盤點、語法、設計及 A01–A12 案例](M09_ABC_CONTRACT.md)。核對契約相對連結、八種拍號容量與 1–24 格拆分算式。既有基準在暫存副本執行 mvn -o clean test 共 649 項，633 通過、16 略過、零失敗與錯誤。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama、瀏覽器、ABC 解析或播放。A01–A12 尚未實作與執行。下一步提案為 M09-02 輸入快照與表頭。

## 2026-12-30 · M08-07 · 跨模組驗收

以 ea8c72f 驗證 M05–M08，[V01–V12](M08_ACCEPTANCE.md) 全數通過。暫存副本 mvn -o clean test 共 649 項，633 通過、16 略過、零失敗與錯誤。node --test 21/21、npm.cmd run build、無頭 Edge 模擬 API 回歸 390 與 1280 像素均通過。未測真實 Ollama、效能及其他瀏覽器。M08 七項任務完成。M09-01 轉換契約設計僅為提案。

## 2026-12-30 · M08-06 · 內部音名拼寫建議

新增 MelodySpelling，接入 MelodyValidator，MelodyParser 保留原稿及 v1 警告。暫存副本 mvn -o clean test 共 649 項，633 通過、16 略過，零失敗與錯誤。新增 MelodySpellingTest 16 項全數通過。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama 或瀏覽器測試。下一步提案為 M08-07 跨模組回歸與 V01–V12 驗收報告。

## 2026-12-30 · M08-05 · 旋律、音域與和聲驗證

旋律接入共用小節規則與診斷，保留 v1 轉換及八拍號行為。首輪新增測試樣本超出 v1 每小節兩個和弦上限，修正樣本後於暫存副本重跑 mvn -o clean test。共 633 項，617 通過、16 略過、零失敗與錯誤。MelodyValidatorTest 6 項、MelodyApiTest 16 項、MelodyParserTest 24 項、MusicValidationBaselineTest 13 項全數通過。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama 或瀏覽器測試。下一步提案為 M08-06 內部音名拼寫建議。

## 2026-12-30 · M08-04 · 和弦小節計數與容量

MeasureRules 已接入 ChordProgressionValidator。暫存副本 mvn -o clean test 共 627 項，611 通過、16 略過，零失敗與錯誤。MeasureRulesTest 5 項、ChordProgressionContractTest 27 項、MusicValidationBaselineTest 13 項、MelodyParserTest 24 項全數通過。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama 與瀏覽器測試。M08-05 旋律、音域與和聲規則整合待核准。

## 2026-12-30 · M08-03 · 共用驗證結果與 v1 映射

完成核心資料型別、雙向映射、巢狀錯誤轉譯與共用路徑轉義。新增 26 項測試。暫存副本 mvn -o clean test 共 622 項，606 通過、16 略過、零失敗與錯誤。前端 node --test 21/21 通過，npm.cmd run build 成功。未執行真實 Ollama 或瀏覽器驗證。下一步提案為 M08-04，抽取小節計數與容量規則並接入和弦驗證。

## 2026-12-29 · M08-02 · 重構前驗證行為基準

新增 21 項離線測試，涵蓋[跨層時值、錯誤順序、位置及 API 契約](M08_VALIDATION_CONTRACT.md)。正式程式不變。暫存副本 mvn -o clean test 共 596 項，580 通過、16 略過、零失敗。五個異動測試類別 69/69 通過。前端 node --test 21/21，npm.cmd run build 成功。未跑真實 Ollama 或瀏覽器。V07、V08 的拼寫建議尚未實作。下一步提案為 M08-03。

## 2026-12-29 · M08-01 · 音樂驗證架構與契約草案

完成 [M05–M07 規則盤點、共用診斷設計及驗收矩陣](M08_VALIDATION_CONTRACT.md)。只改文件。核對草案 8 個相對連結、15 個既有診斷代碼、12 個案例編號與 7 項任務。後端暫存副本 mvn -o clean test 共 575 項，559 通過、16 略過、零失敗。前端 node --test 21/21，npm.cmd run build 成功。未執行實機模型與瀏覽器測試，新增契約與案例尚未實作。下一步提案為 M08-02 補齊既有行為測試。

## 2026-12-29 · M07-13 · 固定候選數量的等音替換

[實測 32/32 通過](M07_TONE_REPLACEMENT.md)，兩調合計調外音率從 59.6% 降至 8.6%，強拍非和弦音率從 78.9% 降至 39.1%。未修改正式提示。暫存副本 mvn -o clean test 575 項，559 通過、16 略過。前端 node --test 21/21，npm.cmd run build 成功。未重跑舊實機模式、瀏覽器，未測其他調性或聽感。建議下一步 M08-01，等音替換待更多案例複驗再決定是否採用。

## 2026-12-29 · M07-12 · 同音異名提示對照

[實機 50/50 通過](M07_TONE_ALIASES.md)，並列拼寫未穩定改善警告，維持正式模板 1.2.0。暫存副本 mvn -o clean test 共 574 項，558 通過、16 略過。前端 node --test 21/21，npm.cmd run build 成功。未重跑瀏覽器及舊版單組實測，未測小調或聽感。下一步提案為 M07-13 固定候選數量的等音替換。

## 2026-12-29 · M07-11 · 旋律調性比較

[五調各五輪](M07_MELODY_KEY_STUDY.md)全部通過生成驗證。Db、Gb 合計 57/108 個調外音，C#、F# 合計 0/108。未修改產品程式或推論設定。暫存副本 mvn -o clean test 共 572 項，556 通過、16 略過。實機另跑 25/25 通過。前端 node --test 21/21，npm.cmd run build 成功。未重跑瀏覽器，未測小調與聽感。下一步提案為 M07-12 同音異名提示對照。

## 2026-12-29 · M07-10 · 和弦到旋律端到端驗收

擴充 check-live-chords.mjs 的 --melodies 模式。[最終兩輪](M07_BROWSER_ACCEPTANCE.md)均通過，10 份畫面旋律與 2 筆延遲回應驗證成功。後端暫存副本 mvn -o clean test 571 項，556 通過、15 略過。前端 node --test 21/21、腳本語法與 npm.cmd run build 通過。實機未觀察到休止符或跨界延音，未驗證聽感。空路由表警告仍存在。下一步提案為 M07-11 固定條件比較調性。

## 2026-12-29 · M07-09 · Vue 和弦與旋律工作區

完成和弦快照、音域設定、旋律顯示、警告定位、取消與過期回應防護。前端 node --test 21/21、npm.cmd run build 通過。node scripts/check-lyrics-recovery.mjs 使用模擬 fetch，Edge 390 與 1280 視窗設定均通過，另檢查旋律區 280px 內容寬度。後端暫存副本 mvn -o clean test 共 571 項，556 通過、15 略過。未測真實瀏覽器至 Ollama 全流程，列為 M07-10 提案。

## 2026-12-29 · M07-08 · 和弦切換與強拍提示

模板 1.2.0 依各小節和弦長度建立節奏，提示音域內的和弦音。最終版[實測兩輪](M07_LIVE_MELODIES.md)各 7/7，換和弦對齊 30/30。暫存副本 mvn -o clean test 571 項，556 通過、15 略過。前端 node --test 15 項通過，npm.cmd run build 成功。未測瀏覽器、冷啟動與聽感。下一步提案為 M07-09 Vue 介面。

## 2026-12-29 · M07-07 · 音域與節奏限制

模板 1.1.0 採用音高分組與四種節奏，原始驗證契約不變。[本機兩輪](M07_LIVE_MELODIES.md)各 6/6 通過，解除 M07-06 阻塞。暫存副本 mvn -o clean test 共 570 項，555 通過、15 略過、零失敗。前端 node --test 15 項通過，npm.cmd run build 成功。未測瀏覽器、冷啟動或聽感。下一步提案為 M07-08 比較和弦對齊候選。

## 2026-12-29 · M07-06 · 本機模型驗收未通過

[兩輪實測](M07_LIVE_MELODIES.md)各 1/6 通過，僅截斷符合預期。一般生成與恢復探測全部超出音域或小節容量。未修改產品程式。暫存副本 mvn -o clean test 共 554 項，539 通過、15 略過、零失敗。前端 node --test 15 項通過，npm.cmd run build 成功。未測瀏覽器，無有效旋律可評估和聲警告。M07-07 提案待核准。

## 2026-12-29 · M07-05 · 旋律 REST API

完成 POST /api/melodies/generate、錯誤映射與警告定位測試。暫存副本 mvn -o clean test 共 553 項，539 通過（含 13 項 MelodyApiTest）、14 略過、零失敗。前端 node --test 15 項通過，npm.cmd run build 成功。使用 MockMvc 與模擬上游，未測實際網路、Ollama 或瀏覽器。下一步提案為 M07-06 本機模型驗收。

## 2026-12-29 · M07-04 · 旋律生成服務

完成 Service、例外分類與模擬 HTTP 測試。暫存副本 mvn -o clean test 共 540 項，526 通過（含新增 16 項）、14 略過、零失敗。前端 node --test 15 項通過，npm.cmd run build 成功。未測真實 Ollama、生成品質、旋律 API 或瀏覽器。下一步提案為 M07-05 REST API。

## 2026-12-29 · M07-03 · 旋律提示與請求組裝

完成提示分離、和弦位置換算與動態 format。暫存副本執行 mvn -o clean test 共 524 項，510 通過（含新增 3 項）、14 略過、零失敗。前端 node --test 15 項通過，npm.cmd run build 成功。僅模擬 HTTP，未測真實 Ollama、生成品質及瀏覽器。下一步提案為 M07-04 旋律生成服務。

## 2026-12-29 · M07-02 · 旋律離線驗證

完成 DTO、嚴格解析、八種拍號、音域、小節容量與和聲警告定位。文件範例通過正式解析與序列化比對。暫存副本執行 `mvn -o clean test` 共 521 項，507 通過、14 略過、零失敗。前端 `node --test` 15 項通過，`npm.cmd run build` 成功。未測真實 Ollama、瀏覽器、播放與匯出。下一步提案為 M07-03 提示與請求組裝。

## 2026-12-29 · M07-01 · 旋律契約設計

完成[旋律契約](M07_MELODY_CONTRACT.md)、請求外層與旋律輸出 Schema 草案及離線範例。暫存副本 mvn -o clean test 共 499 項，485 通過、14 跳過，零失敗與錯誤。MelodyContractExamplesTest 12 項全過。前端 node --test 15 項全過，npm run build 成功。未實作正式旋律解析、警告或 API，未執行 Ollama、瀏覽器、ABC、播放與 MIDI 實測。建議接續 M07-02。

## 2026-12-29 · M06-10 · 調性與轉位品質評估

完成 DiatonicTriads、chords-structured 1.2.0、生成低音限制與[三版瀏覽器比較](M06_CHORD_QUALITY.md)。初版實測曾出現 INVALID_BASS，新增條件約束後六項實機 API 探測通過。定稿兩輪 Edge 複驗 13/13，72 個和弦有 1 個警告，第一／第二轉位為 39／16，兩次 400 後恢復。暫存副本 mvn -o clean test 共 487 項，473 通過、14 跳過，零失敗與錯誤。Node 15 項、前端建置及雙視窗 Edge 模擬回歸通過。未測聽感、其他模型與硬體。既有路由警告仍在。下一步提案為 M07-01。

## 2026-12-29 · M06-09 · 真實瀏覽器端到端驗收

新增 check-live-chords.mjs 與[驗收報告](M06_BROWSER_ACCEPTANCE.md)。兩輪 Edge 實測通過，13 筆有效和弦生成、2 筆刻意輸入錯誤與 2 筆歌詞生成。74 個和弦均為原位，39 個調外標記與回應相符。node --test 15 項全過，npm run build 成功，Edge 兩種視窗模擬回歸通過。暫存副本 mvn -o clean test 共 483 項，469 通過、14 跳過、零失敗與錯誤。Maven 打包因憑證失敗，實測由編譯類別啟動。Vue Router 出現未匹配首頁警告。未測封裝 JAR、真實非原位、網路故障及聽感。建議 M06-10 評估調性與轉位。

## 2026-12-29 · M06-08 · Vue 和弦創作介面

新增和弦 API 模組、創作工作區、逐小節轉位與警告顯示、取消和失敗恢復。Node 15 項全過，npm run build 成功。無頭 Edge 設定 390 與 1280 像素視窗，使用模擬 fetch 通過歌詞及和弦切換、警告、取消、逾時、晚到回應與長符號排版檢查。暫存副本 mvn clean test 共 483 項，469 通過、14 跳過，零失敗與錯誤。未執行瀏覽器到真實 Ollama 的端到端測試，也未測實體手機。建議接續 M06-09。

## 2026-12-29 · M06-07 · 時值限制與複驗

採用 21 種音名列舉、ChordUnitPatterns、chords-structured 1.1.0 和依請求產生的 format，保留既有驗證。兩次中間實驗各失敗 5/6，最終[兩輪實測](M06_LIVE_CHORDS.md)各通過 6/6。一般案例 8/8、截斷 2/2、恢復 2/2，4 與 8 小節仍有調外警告。暫存副本 mvn clean test 共 483 項，469 通過、14 跳過（含另行執行的實測套件）、零失敗與錯誤。新增 Schema 測試 8 項通過。npm run build 成功。未測瀏覽器、聽感與其他模型。下一步提案 M06-08。

## 2026-12-29 · M06-06 · 實機驗收未通過

[兩輪本機測試](M06_LIVE_CHORDS.md)各 6 項，第一輪失敗 3 項，第二輪失敗 4 項。一般生成 3/8 合格，刻意截斷 2/2 正確拒絕，恢復探測 0/2 合格。Ollama 未完整轉換音名規則。獨立暫存副本 mvn clean test 共 475 項，461 通過、14 跳過（含實測套件），零失敗與錯誤。npm run build 成功。未測實際逾時、瀏覽器及聽感。M06-07 改善待核准，未提交失敗驗收。

## 2026-12-29 · M06-05 · 和弦 REST API

新增 POST /api/chords/generate、統一錯誤 DTO 及 MockMvc 測試。暫存副本 mvn clean test 共 474 項，461 通過、13 跳過、零失敗與錯誤。ChordApiTest 13 項及 LyricsApiTest 165 項全過。前端 npm run build 成功。和弦測試使用模擬 HTTP，未測真實 Ollama、實際網路逾時、和弦端點的實體 HTTP 連線或瀏覽器。下一步提案為 M06-06。

## 2026-12-29 · M06-04 · 和弦生成服務

串接提示、OllamaClient 與驗證器，新增回應 DTO 和錯誤分類。首輪發現空物件解碼失敗分類錯誤，修正後暫存副本 mvn clean test 共 461 項，448 通過、13 跳過，零失敗與錯誤。新增服務測試 16 項全過。前端 npm run build 成功。未測真實 Ollama、實際網路逾時、和弦 API 或瀏覽器。下一步提案為 M06-05。

## 2026-12-29 · M06-03 · 和弦提示與請求組裝

完成 chords-structured 1.0.0、共用 Schema 載入與模擬 HTTP 契約測試。暫存副本 mvn clean test 共 445 項，432 通過、13 跳過、零失敗與錯誤。新增 5 項全過，既有 StructuredLyricsContractTest 37 項、StructuredLyricsServiceTest 11 項全過。前端 npm run build 成功。未測真實 Ollama、和弦 API 或瀏覽器。下一步建議 M06-04 生成服務。

## 2026-12-29 · M06-02 · 和弦 DTO 與離線驗證

實作請求與回應解析、Draft 2020-12 Schema、轉位與小節檢查、調外音警告及 JSON Pointer 診斷。沿用既有相依。暫存副本 mvn clean test 共 440 項，427 通過、13 跳過、零失敗與錯誤，含和弦契約 27 項全過。前端 npm run build 成功。未執行 Ollama、和弦 HTTP 或瀏覽器實測。M06-03 提案為 Prompt Builder 與請求組裝測試。

## 2026-12-29 · M06-01 · 和弦進行契約設計

完成[契約、案例及 Schema 草案](M06_CHORD_CONTRACT.md)。暫存副本執行 mvn clean test 共 413 項，400 通過、13 跳過、零失敗與錯誤。另編譯執行文件 Java 範例，驗證容量、超量、未滿、低音及調外提示。前端 npm run build 成功。自訂欄位檢查接受一份輸出、拒絕六份格式負例。未用完整 Draft 2020-12 驗證器，未測 Ollama、API 接線或瀏覽器。下一步建議 M06-02。

## 2026-12-29 · M05-11 · 領域模型驗收通過

新增三項跨模型測試並核對領域文件，未變更正式程式或相依。暫存副本 mvn clean test 共 413 項，400 通過、13 跳過、零失敗與錯誤，含新增三項全過。前端 npm run build 成功。未執行 Ollama 實測、瀏覽器操作、ABC、播放及 MIDI 驗證。M06-01 資料契約設計待核准。

## 2026-12-29 · M05-10 · 速度模型

完成 Tempo 與六項測試，涵蓋正整數邊界、空值、拍號、事件、小節與精度。暫存副本 mvn clean test 共 410 項，397 通過、13 跳過、零失敗與錯誤。TempoTest 六項全過。前端 npm run build 成功。未執行 Ollama 實測、瀏覽器操作、ABC、MIDI 或播放驗證。下一步提案為 M05-11 最終驗收。

## 2026-12-29 · M05-09 · 三和弦模型

新增 ChordQuality、Chord、ChordTest。暫存副本 mvn clean test 共 404 項，391 通過、13 跳過。三和弦 8/8 通過，內含 882 組根音、性質與低音判斷。前端 npm run build 通過。未執行 Ollama、瀏覽器、ABC 或 MIDI 檔案測試。下一步提案 M05-10。

## 2026-12-29 · M05-08 · 調性模型

新增 Mode、MusicalKey、MusicalKeyTest。暫存副本 mvn clean test 共 396 項，383 通過、13 跳過。調性測試 8/8 通過，內含 882 組調內外判斷。前端 npm run build 通過。未執行 Ollama、瀏覽器、ABC 或 MIDI 檔案測試。下一步提案 M05-09。

## 2026-12-29 · M05-07 · 音高類別

新增 PitchClass、PitchClassTest 及 Pitch.toPitchClass()。暫存副本 mvn clean test 共 388 項，375 通過、13 跳過。音高類別 26/26 通過，涵蓋 21 種拼寫、十二個半音位置、跨八度轉換、同音異名、MIDI 邊界與空值。前端 npm run build 通過。未執行 Ollama、瀏覽器、ABC 或 MIDI 檔案測試。下一步提案 M05-08。

## 2026-12-29 · M05-06 · 單聲部小節

新增 Measure、Measure.Validation 及 MeasureTest，涵蓋案例 A 至 G、空草稿、首個超拍位置、精度、不可變性與空參照。暫存副本 mvn clean test 共 362 項，349 通過、13 跳過，含 MeasureTest 12/12。前端 npm run build 通過。未執行 Ollama、瀏覽器、ABC 或 MIDI 檔案測試。下一步提案 M05-07。

## 2026-12-29 · M05-05 · 拍號模型

新增 TimeSignature 及 TimeSignatureTest，保留原始拍號並計算完整小節容量。暫存副本 mvn clean test 共 350 項，337 通過、13 跳過，含拍號測試 21/21。前端 npm run build 通過。未測 Ollama、瀏覽器、ABC 或 MIDI 匯出。尚未實作小節事件驗證，下一步提案 M05-06。

## 2026-12-29 · M05-04 · 音符與休止符

新增 MusicalEvent、Note、Rest 及 MusicalEventTest。暫存副本 mvn clean test 共 329 項，316 通過、13 跳過，含事件測試 5/5。前端 npm run build 通過。未執行 Ollama、瀏覽器、ABC 或 MIDI 檔案測試。拍號與小節驗證尚未實作。下一步提案 M05-05。

## 2026-12-29 · M05-03 · NoteDuration 精確時值

新增 NoteDuration 與 NoteDurationTest。暫存副本 mvn clean test 共 324 項，311 通過、13 跳過，含時值測試 13/13 通過。前端 npm run build 通過。未執行 Ollama、瀏覽器、記譜或 MIDI 檔案測試。下一步提案 M05-04。

## 2026-12-29 · M05-02 · Java 音高模型

新增 NoteName、Accidental、Pitch 和 PitchTest。首輪誤將 Ab9 預期為 127，已修正為越界反例。暫存副本重跑 mvn clean test 共 311 項，298 通過、13 跳過，含音高 23/23 通過，遍歷 128 個 MIDI 編號。前端 npm run build 通過。未執行 Ollama 實機、瀏覽器或 MIDI 檔案測試。下一步提案 M05-03。

## 2026-12-29 · M05-01 · 基礎樂理與音樂模型

完成[模型設計與驗算案例](M05_MUSIC_DOMAIN.md)。臨時 Node 腳本讀取文件，核對 9 個音高、7 個小節及案例 A 的起點和總秒數。暫存副本 mvn clean test 共 288 項，275 通過、13 跳過。前端 npm run build 通過。未實作或測試 Java 音樂模型、ABC 轉換、MIDI 匯出，未重跑 Ollama 實機及瀏覽器測試。下一步提案 M05-02。

## 2026-12-28 · M04-08 · 最終驗收

[報告](M04_ACCEPTANCE.md) 記錄同一 Edge 工作階段三語結構化與英文純文字實機生成 4/4 通過。乾淨副本 Maven 275 通過、13 跳過，Node 14 通過，前端建置與模擬 Edge 恢復測試通過。另核對 M04-06 歷史九例，未重做九次推論、完整逾時等待、跨瀏覽器或人工評分。M04 8/8 完成，M05-01 僅提案。

## 2026-12-28 · M04-07 · Vue 結構化歌詞整合

新增格式選擇、回應檢查與三語分段顯示。前端 API 測試 11/11，npm run build 通過。Edge 模擬驗證三語、64 種選填組合、錯誤、取消、重試及跨格式遲到回應。臨時無頭 Edge 經 Vite、Spring Boot、Ollama 兩次確認英文歌名、五段標題及二十行。既有首頁路由警告仍存在。暫存副本 mvn clean test 共 288 項，275 通過、13 跳過。未測繁中與日文實機瀏覽器、其他瀏覽器或完整 200 秒等待。下一步提案 M04-08。

## 2026-12-28 · M04-06 · 三語實機驗收

[實機報告](M04_LIVE_REPORT.md) 九例均成功，繁中 13/60 行達標。暫存副本 mvn clean test 共 288 項，275 通過、13 跳過，另啟用實機測試 9/9。前端建置通過。未測瀏覽器、併發或人工品質。下一步提案 M04-07。

## 2026-12-28 · M04-05 · 結構化歌詞 HTTP 端點

新增 StructuredLyricsController。LyricsApiTest 以本機 Spring Boot HTTP 與模擬 Ollama 驗證 165 項，含新增 14 項。暫存副本 mvn clean test 共 287 項，275 通過、12 跳過。前端 npm run build 通過。未執行真實模型、瀏覽器或新端點實際逾時測試。下一步提案 M04-06 三語實機驗收。

## 2026-12-28 · M04-04 · Ollama 結構化請求與回應

11 項模擬服務測試通過。缺少 done 時由 Spring 包裝反序列化錯誤，與 done=false 分開測試。暫存副本 mvn clean test 共 273 項，261 通過、12 跳過。前端 npm run build 通過。未執行實機模型、瀏覽器或新端點測試。下一步提案 M04-05。

## 2026-12-28 · M04-03 · Java 結構化歌詞解析與驗證

新增 DTO、解析器、驗證器及統一異常。37 項契約測試通過。暫存副本 mvn clean test 共 262 項，250 通過、12 跳過，確認 Schema 位於 target/classes。前端 npm run build 通過。未驗證打包後啟動、Ollama 實機與瀏覽器，尚未新增端點。下一步提案 M04-04。

## 2026-12-28 · M04-02 · 離線契約測試

[重跑方法](M04_LYRICS_CONTRACT.md)。離線 30 項通過。暫存副本 mvn clean test 共 255 項，243 通過、12 跳過，前端 npm run build 通過。dependency:tree 因 Maven 外掛下載憑證鏈驗證失敗，改以離線編譯除錯輸出確認 networknt 3.0.9 為 test、Jackson 3.1.8 為 compile。未測實機生成、新端點及瀏覽器。下一步提案為 M04-03 Java 解析與驗證。

## 2026-12-28 · M04-01 · 結構化歌詞契約

完成[設計與驗收案例](M04_LYRICS_CONTRACT.md)及 Schema 草案，未更動執行程式。暫存副本 mvn clean test 共 225 項，213 通過、12 跳過。前端 npm run build 通過。臨時 Node 腳本檢查範例及 10 個結構、3 個語意反例均符合預期。尚未以標準 Schema 驗證器、Java 新端點或 Ollama 實機驗證。下一步提案為 M04-02 離線契約測試。

## 2026-12-28 · M03-32 · 整體驗收

[逐項驗收報告](M03_ACCEPTANCE.md)。本輪以 4b532ec 為基準，擴充 Edge 驗收腳本，修正 README 與架構頁的四欄及離線驗證舊描述。Maven 225 項中 213 通過、12 預設略過。另啟用三語、效能和九例離線結構測試，全數通過。Node 12 項、前端建置、Edge 模擬與英文真實端到端通過。139 份既有實驗檔還原後雜湊一致。

本輪繁中實機樣本句長達標 2/20。舊批次溫度與模板比較重跑分析，未重做全部推論、冷啟動、併發或人工評分。M03 任務 32/32 完成。M04-01 僅提案，未開始實作，未合併、推送或發布。

## 2026-12-28 · M03-31 · 異常與恢復

先重現五種誤收，包括模型缺漏、空白或數字、數字歌詞與字串 done。收緊必要欄位後，無效上游回應及 HTTP 400、500、502、503、504 都回 502，後續正常請求可成功。用同一 Java 客戶端及本機模擬服務測試連線失敗與 500 毫秒讀取逾時後恢復。

mvn clean test 共 225 項，213 通過、12 略過，139 份既有實驗檔案雜湊一致。另跑 LiveLyricsTest 繁中、英文、日文均通過。npm run build 成功，Node API 9 項通過。無頭 Edge 模擬 fetch 驗證取消、過期回應、失敗保留歌詞與截斷提示、加速逾時和重試。重跑方式見 [README](../README.md)。

未中斷真實 Ollama、未實等正式 180 秒及 200 秒逾時、未測其他瀏覽器、其餘實驗或品質評分。下一步提案為 M03-32 整體驗收。

## 2026-12-28 · M03-30 · 三語效能基準

新增測試端量測及分析腳本，未修改正式 API。[11 筆實測](LYRICS_PERFORMANCE_REPORT.md)首筆 85.03 秒，末筆同一請求 2.45 秒。暖機後九例中位數 2.36 秒。所有速度已用原始生成統計複算。

mvn clean test 共 210 項，198 通過、12 略過，138 份既有實驗檔案還原後雜湊一致。另跑 LiveLyricsPerformanceTest 通過。Node 效能腳本測試和前端 API 測試各 3 項通過，npm run build 成功。未測瀏覽器、併發、GPU 使用率、品質評分及其他實機實驗。下一步提案為 M03-31 異常與恢復。

## 2026-12-28 · M03-29 · 繁中模板比較

三情境、兩版、正反順序兩輪，實機生成 12 份並由 Node 腳本核對。正式版 54/120 行達標，候選版全部標題多頓號，嚴格字數指標 NA。診斷複核候選版 0/112 行達標，兩份缺橋段。維持正式 1.0.0。[報告](LYRICS_TEMPLATE_REPORT.md)

mvn clean test 成功，另跑 mvn test 確認 206 項中 195 通過、11 略過。單獨啟用 LiveLyricsTemplateComparisonTest 通過。npm run build 與 Node API 測試 3 項通過。未跑英日實機、多種子、人工品質評分及瀏覽器操作。下一項提案為 M03-30 效能紀錄。

## 2026-12-28 · M03-28 · 三組溫度比較

本機實測 27/27 完成，三組均未截斷。溫度 0.3、0.7、1.0 繁中分別達標 16、22、25 行，各 60 行。另核對原文副歌差異與漢字計數。0.7 與舊批次只有 6/9 全文相同，未調整正式設定。[報告與限制](LYRICS_TEMPERATURE_REPORT.md)。

mvn clean test 通過，另跑 mvn test 確認 204 項中 194 通過、10 略過。npm run build 與 Node API 測試 3 項通過。比較腳本完成 27 份 JSON 分析。未執行瀏覽器、人工品質評分、多種子或其餘實機研究。下一步提案為 M03-29 模板比較。

## 2026-12-28 · M03-27 · 歌詞結構驗證

新增 LyricsStructureValidator、16 項單元測試及離線批次報告。M03-26 的九份 JSON 均通過歌名、段序與行數，副歌一致 8/9，繁中句長 6/60 達標。逐列核對[報告](LYRICS_STRUCTURE_REPORT.md)與輸出 JSON 一致。

mvn clean test 共 202 項，193 通過、9 略過。另跑 LyricsStructureReportTest 通過。實驗資料還原核對完成。npm run build 與 Node API 測試 3 項通過。未重跑 Ollama、瀏覽器或人工品質評分。下一項建議為 M03-28 控制變因比較參數。

## 2026-12-28 · M03-26 · 固定三語案例與評分表

新增[評估指南](LYRICS_EVALUATION.md)、[空白評分表](LYRICS_SCORECARD.csv)、固定案例與離線和實機測試。mvn clean test 共 185 項，177 通過、8 略過。既有 88 份樣本雜湊一致。npm run build 成功，Node API 測試 3 項通過。

另跑 LiveLyricsEvaluationTest 九例全數通過。runId e4fc0187-805e-44e0-a4ed-963193bb5504，核對九個 JSON 與 CSV 案例 ID、模板 ID、版本 1.0.0 及六項參數。九例 truncated 均為 false。本機該輪另存已填識別欄位的 scorecard.csv，未提交生成資料。未執行結構自動驗證、人工品質評分、瀏覽器或其餘實機實驗。下一項提案為 M03-27 歌名、段落及句數驗證。

## 2026-12-28 · M03-25 · 模板完整性與回歸測試

三語 1.0.0 加入固定 system 和 user 全文基準，補測空字串、特殊符號、語言名稱及版本字串誤用為 ID。未修改正式程式或提示詞。mvn clean test 共 183 項，176 通過、7 略過，包含 Builder 12 項及模板 22 項。88 份實驗樣本還原後雜湊一致。npm run build 成功，Node API 測試 3 項通過。

另跑 LiveLyricsTest 通過。繁中、英文、日文均回傳 200、預期模型與非空歌詞，報告列出正確 ID 和 1.0.0。未執行其餘六項實驗、瀏覽器互動或歌詞品質評分。M03 第四階段完成，下一項提案為 M03-26 固定三語評估案例與評分表。

## 2026-12-28 · M03-24 · 模板版本追蹤

三語模板各自從 1.0.0 起算，版本隨請求傳至成功回應標頭與實驗紀錄。新增 11 項版本格式、三語標頭、JSON 相容及樣本版本檔測試。mvn clean test 共 178 項，171 通過、7 略過。另跑 LyricsApiTest 與 LiveLyricsTest 共 138 項通過，實機回報 lyrics-zh-Hant、lyrics-en、lyrics-ja 均為 1.0.0。npm run build 成功，Node API 測試 3 項通過。

88 份原樣本還原後雜湊一致，未回填版本。未重跑六項完整參數實驗、瀏覽器互動或歌詞品質評分。下一項建議 M03-25 模板變數、缺值和未知模板測試。

## 2026-12-28 · M03-23 · 語言與創作條件

三語 LyricsPromptTemplate 新增曲風、情緒及韻律指引。LyricsPromptBuilderTest 新增三例，核對自訂條件與多行輸入隔離。mvn clean test 共 167 項，160 通過、7 略過。88 份樣本還原核對完成。npm run build 成功，Node API 測試 3 項通過。

另跑兩輪 LiveLyricsTest，qwen3:4b-instruct 以「雨後的希望」、流行音樂、溫暖且充滿盼望生成三語歌詞。六份均回傳 200、預期模型、非空內容，逐份核對五段各四行與兩次相同副歌。首輪繁中多行過短、英文缺 Title:。加強輸出前檢查後，第二輪英文標題符合要求，繁中含重複副歌僅 6/20 行符合 8–12 個漢字，仍需後續評估。未固定種子，無法推論因果。

未測瀏覽器、其他六項實機實驗、多曲風情緒對照、音節拍數及可唱性。下一項提案為 M03-24 模板版本。

## 2026-12-28 · M03-22 · 集中管理歌詞提示詞模板

從 82ebf07 建立 feature/lyrics-prompt-templates。抽出 LyricsPromptTemplate，Builder 保留 user 組裝與既有介面。扣除 Java 文字區塊共同縮排後，三語 system 全文與前版相同。未改 HTTP 契約或新增依賴。

mvn clean test 共 164 項，157 通過、7 略過，含 12 項新模板測試。88 份實驗樣本還原後雜湊一致。npm run build 成功，Node API 測試 3 項通過。未執行瀏覽器、真實 Ollama 或品質評分。下一步提案為 M03-23 語言與創作模板。

## 2026-12-28 · M03-21 · 取消與錯誤恢復

新增取消、前端逾時與回應驗證。等待、失敗與取消均保留上次歌詞、模型和截斷提示。frontend 執行 node --test test/lyricsApi.test.js 三項通過，npm run build 成功。臨時無頭 Edge 模擬 fetch，驗證中止訊號、重試、過期成功及失敗、HTTP 400/502/503/504/500、網路失敗、異常內容、加速逾時、恢復和既有面板回歸，均通過。

mvn clean test 共 152 項，145 通過、7 略過。88 份樣本還原後雜湊一致。未測實際 200 秒等待、卸載互動、其他瀏覽器或真實 Ollama 端到端生成。未實作後端推論中止。下一項提案為 M03-22 模板管理。

## 2026-12-28 · M03-20 · 恢復模型預設值

LyricsOptionsPanel 新增重設按鈕，補充詞元及抽樣說明。臨時無頭 Edge 腳本模擬 fetch，驗證重複重設、清除多欄錯誤、保留四欄歌曲資料與歌詞及截斷提示、重設不送出請求、下次只送出四欄。四種模式與 64 種組合回歸通過。

npm run build 成功。mvn clean test 共 152 項，145 通過、7 略過，88 份樣本還原後雜湊一致。未執行真實 Ollama 端到端生成或其他瀏覽器測試。下一項提案為 M03-21 錯誤與取消。

## 2026-12-28 · M03-19 · 創作模式

新增 lyricsPresets.js 與面板模式選單，選值依據見 ADR-019。npm run build 通過。臨時無頭 Edge 腳本模擬 fetch，四種模式切換、畫面與 JSON 一致、保留種子與資源、各欄手動切回自訂、錯誤恢復及原 64 組請求與截斷提示均通過。

mvn clean test 共 152 項，145 通過、7 略過。88 份樣本還原後雜湊一致。未跑真實 Ollama 端到端生成、品質評分或其他瀏覽器。下一項提案為 M03-20 恢復預設。

## 2026-12-28 · M03-18 · 種子與資源控制

六欄透過 options-change 一起驗證及送出。npm run build 通過。臨時無頭 Edge 腳本模擬 fetch，核對 64 種組合、合法邊界、12 組非法值、收合阻擋與修正、截斷提示顯示及清除，全部通過。

mvn clean test 共 152 項，145 通過、7 略過。88 份樣本還原後雜湊一致。前後端分段驗證，未測真實 Ollama 端到端生成或其他瀏覽器。下一項提案為 M03-19 預設組合。

## 2026-12-28 · M03-17 · 抽樣控制

LyricsOptionsPanel 與 LyricsGenerator 已串接三項抽樣參數。npm run build 成功。以臨時無頭 Edge 腳本攔截 fetch，八種有無組合、溫度 0、清空、試填欄位隔離、越界、非整數 Top-K、收合阻擋與修正後送出均通過。

mvn clean test 共 152 項，145 通過、7 略過，88 份樣本還原後雜湊一致。LyricsApiTest 透過模擬 Ollama 核對 temperature、top_k、top_p。前後端分段驗證，未跑真實模型端到端測試或其他瀏覽器。下一步建議 M03-18。

## 2026-12-28 · M03-16 · Vue 進階設定預覽

新增 LyricsOptionsPanel 並接入 LyricsGenerator。六個數字欄位提供用途與範圍提示，預設收合。無新增依賴。

無頭 Edge 搭配模擬 fetch 驗證初始收合、六欄越界與合法提示、收合保留草稿。初始、錯誤值收合、合法值展開三次送出均為相同四欄。npm run build 成功。mvn clean test 共 152 項，145 通過、7 略過、0 失敗。88 份樣本還原後雜湊一致。未跑真實 Ollama 或其他瀏覽器。下一步建議 M03-17 串接抽樣參數。

## 2026-12-28 · M03-15 · 六項生成參數驗收

從 ec1dd22 建立 feature/lyrics-options-acceptance。只更新測試及文件。LyricsApiTest 新增 73 個測試案例，包含 64 種選填組合、兩組邊界、六欄錯誤型別與一筆破損 JSON。每種組合以四欄請求為基準，比較省略及明確傳 null 的實際 HTTP 內容與回應。模擬上游驗證 options 欄名、數值、零值保留、提示詞與統計欄位。既有單欄測試涵蓋越界值。非法請求回傳 400，未呼叫上游。

程式碼審查保留 LyricsRequest 的型別、範圍與空白檢查。LyricsOptionsMapper 只轉換欄位，OllamaRequest 處理空選項，現階段無須另增依賴。未來若出現跨欄位規則，可評估獨立驗證器。numCtx 與 numPredict 單欄合法不保證提示詞及輸出都能容納。

mvn clean test 共 152 項，145 通過、0 失敗、7 項實機測試依設定略過。另跑 LiveLyricsTest 通過，繁中、英文、日文均回傳 200、預期模型及非空歌詞。npm run build 成功，先前 88 份樣本還原核對完成。未重跑其餘六項實機實驗、瀏覽器互動或歌詞品質評分。第二階段已驗收，下一項提案為 M03-16 Vue 參數元件。

## 2026-12-28 · M03-14 · Context Window

從 6d56037 建立 feature/lyrics-context-window。mvn clean test 共 79 項，72 通過，7 項實機測試預設略過。另跑 LiveContextTest 通過，耗時 454.2 秒。npm run build 與 analyze-context.mjs 成功。未重跑其餘六項實機測試、長文壓力測試或瀏覽器操作。下一項建議 M03-15 參數整體驗證。

RTX 5060 Laptop GPU（8151 MiB），qwen3:4b-instruct。透過歌詞 HTTP API，固定繁中「雨後的希望」、流行音樂、溫暖且充滿盼望，temperature 1.0、topK 20、topP 0.5、seed 42、numPredict 512。視窗由小到大，各跑兩次。[操作方式](../README.md)。

| 實際視窗 | 模型顯存 MiB | GPU 0 已用 MiB | 系統 RAM 已用 MiB | 載入 ms | 提示詞 ms | Token/s |
|---:|---:|---:|---|---|---|---|
| 1024 | 2593 | 2702 | 11677 / 11723 | 45002 / 41 | 29737 / 17 | 22.0 / 88.6 |
| 2048 | 2738 | 2848 | 11581 / 11573 | 50423 / 20 | 29486 / 12 | 22.4 / 100.9 |
| 4096 | 3028 | 3138 | 11593 / 11593 | 50968 / 22 | 30004 / 17 | 22.1 / 88.5 |
| 8192 | 3608 | 3718 | 10956 / 10998 | 50726 / 24 | 29836 / 17 | 22.5 / 99.9 |
| 16384 | 4768 | 4878 | 11333 / 11360 | 50729 / 27 | 29635 / 17 | 21.9 / 88.4 |

斜線分隔首次與重跑。顯存兩次相同。每筆生成後取樣，非峰值。系統 RAM 含其他程式。實際容量均符合請求，Ollama size_vram / size 均為 100%，與 GPU 運算使用率不同。每筆輸入 215、輸出 190 Token，全部 stop。首次有載入成本，重跑可重用提示詞快取。各容量首次歌詞一致，重跑也一致，但兩批橋段四行不同。未隔離快取等因素，無法判定差異成因。短提示詞未顯示擴大視窗的內容優勢，保留模型預設。

## 2026-12-28 · M03-13 · 生成長度與速度

從 a49ef9f 建立 feature/lyrics-num-predict。mvn clean test 共 72 項，66 通過，6 項實機測試依設定略過。另跑 LiveLyricsTest、LiveNumPredictTest 均通過。npm run build 成功。未操作瀏覽器或重跑前四組抽樣實驗。下一項建議 M03-14 Context Window。

暖機後以 qwen3:4b-instruct 透過本機 API 生成繁中「雨後的希望」，流行音樂、溫暖且充滿盼望，temperature 1.0、topK 20、topP 0.5，未指定 numCtx。下列計數依 seed 42、123、2026 排列。[重跑及分析指令](../README.md)。

| 上限 | 實際 Token | 停止原因 | 五段各四行 | 平均生成秒數 | Token/s |
|---:|---|---|---:|---:|---:|
| 32 | 32/32/32 | length | 0/3 | 0.298 | 107.5 |
| 64 | 64/64/64 | length | 0/3 | 0.628 | 101.9 |
| 128 | 128/128/128 | length | 0/3 | 1.273 | 100.6 |
| 256 | 190/212/199 | stop | 3/3 | 2.000 | 100.2 |
| 512 | 190/212/199 | stop | 3/3 | 2.002 | 100.0 |
| 1024 | 190/212/199 | stop | 3/3 | 2.003 | 100.0 |

速度為組內總 eval_count 除以總 eval_duration 換算的秒數，不含載入、提示詞處理及網路。結構僅檢查歌名標示、標題順序與行數。三個較高上限在各自相同種子下逐字一致。本次只測單一繁中主題，未據此改動預設。

## 2026-12-28 · M03-12 · Seed

從 9c4e2cf 建立 feature/lyrics-seed。模擬 HTTP 驗證 seed 單獨指定、組合、零值、最大值、連續請求不殘留、null 省略與非法值攔截。mvn clean test 共 62 項，57 通過，5 項實機測試預設略過。另跑 LiveLyricsTest、LiveSeedTest 均通過。npm run build 成功。未重跑前三個抽樣實驗或操作瀏覽器。

LiveSeedTest 經本機歌詞 API 呼叫 qwen3:4b-instruct。繁中「雨後的希望」、流行音樂、溫暖且充滿盼望，固定 topK 20、topP 0.5。未指定 num_predict 或 num_ctx。每組按表列順序送出三次，直接比較完整歌詞字串（含空白）。[重跑方式](../README.md)。

| 檔名前綴 | Seed | Temperature | 不同文本數 |
|---|---|---|---:|
| fixed | 42 | 1.0 | 1/3 |
| different | 42、123、2026 | 1.0 | 3/3 |
| automatic | 省略 | 1.0 | 3/3 |
| temperature | 42 | 0.3、1.0、1.3 | 3/3 |
| zero | 0 | 1.0 | 1/3 |

跨組 seed 42、溫度 1.0 的五筆完全相同。測試只要求模型名稱正確和歌詞非空，重現性為本次觀察。未比較不同版本、硬體或模型。下一項提案為 M03-13 Num Predict。

## 2026-12-28 · M03-11 · Top-P

從 e0f4f24 建立 feature/lyrics-top-p。新增選填 topP 與 LyricsOptionsMapper，模擬 HTTP 測試確認單獨及組合參數、null、上下界、型別與無效請求攔截。mvn clean test 共 56 項，52 通過，4 項實機測試預設略過。另跑 LiveLyricsTest 和 LiveTopPTest 均通過。npm run build 成功。未重跑溫度與 Top-K 生成或操作瀏覽器。

LiveTopPTest 直接使用 OllamaClient，沿用 M03-10 的模型、繁中主題、提示詞、三個 seed、temperature 1.0、num_predict 512 和 num_ctx 4096，固定 top_k 20。兩次實驗共用 analyze-sampling.mjs。重跑方式見 [README](../README.md)。

| P | 不同文本 | 五段順序及各四行符合 | 8–12 漢字行數 | 額外重複行 | 不同詞數 / 總詞數 |
|---|---:|---:|---:|---:|---:|
| 0.3 | 3/3 | 2/3 | 0/68 | 7 | 135/258 |
| 0.5 | 3/3 | 3/3 | 54/60 | 0 | 168/263 |
| 0.7 | 3/3 | 3/3 | 30/60 | 6 | 172/288 |
| 0.9 | 3/3 | 3/3 | 38/60 | 4 | 181/279 |
| 1.0 | 3/3 | 3/3 | 31/60 | 0 | 168/239 |

句長包含全部歌詞行。逐首統計額外重複行與合併分詞時排除完全重唱的第二段副歌。0.3 全為六或七字，0.5 達標率 90%。1.0 三份結果與 M03-10 的 K=20 組逐位元組相同。單一主題、每組三首，未評估押韻與可唱性，保留模型預設。下一項建議 M03-12 Seed。

## 2026-12-28 · M03-10 · Top-K

從 480ec3e 建立 feature/lyrics-top-k。歌詞 API 可單獨傳 topK 或合併 temperature。模擬 HTTP 測試驗證整數映射、null、邊界、錯誤型別及越界拒絕。mvn clean test 共 47 項，44 通過、3 項實機測試預設略過。另跑 LiveLyricsTest 和 LiveTopKTest 均通過。未重跑溫度實驗或瀏覽器互動。npm run build 成功。

LiveTopKTest 暖機後透過 Client 固定 qwen3:4b-instruct、繁中「雨後的希望」、流行音樂、溫暖且充滿盼望。每組使用 seed 42、123、2026，temperature=1.0、top_p=1.0、num_predict=512、num_ctx=4096。重跑方式見 [README](../README.md)。

| K | 不同文本 | 五段順序及各四行符合 | 8–12 漢字行數 | 額外重複行 | 不同詞數 / 總詞數 |
|---|---:|---:|---:|---:|---:|
| 1 | 1/3 | 3/3 | 3/60 | 0 | 62/207 |
| 5 | 3/3 | 3/3 | 24/60 | 0 | 157/233 |
| 20 | 3/3 | 3/3 | 31/60 | 0 | 168/239 |
| 40 | 3/3 | 1/3 | 13/68 | 6 | 169/260 |
| 100 | 3/3 | 1/3 | 18/72 | 11 | 166/284 |

句長計入全部歌詞行。重複與分詞排除完全相同的第二次副歌，逐首計算額外重複行，合併每組三首以 Intl.Segmenter 分詞。K=40、100 各兩首多出副歌。詞數比例受長度及斷詞影響，單一主題不足以選定預設值。下一項提案為 M03-11 Top-P。

## 2026-12-28 · M03-09 · Temperature

從 d5cea60 建立 feature/lyrics-temperature。歌詞 API 選填 temperature，範圍見[使用說明](../README.md)。模擬 HTTP 驗證省略、null、0、2、中間值與無效輸入，無效值在呼叫模型前被拒絕。mvn clean test 共 39 項，37 通過，兩項實機測試另行執行均通過。npm run build 成功。未測瀏覽器。

LiveTemperatureTest 透過 Client 固定 qwen3:4b-instruct、繁中「雨後的希望」、流行音樂、溫暖且充滿盼望。每輪暖機後用相同三組 seed（42、123、2026），固定 top_k=20、top_p=0.8、num_predict=512、num_ctx=4096。兩輪 15 組輸出逐份相同，以下僅計一輪。

| 溫度 | 不同文本 | 五段順序及各四行符合 | 8–12 漢字行數 |
|---|---:|---:|---:|
| 0.0 | 1/3 | 3/3 | 3/60 |
| 0.3 | 3/3 | 3/3 | 21/60 |
| 0.7 | 3/3 | 2/3 | 44/64 |
| 1.0 | 3/3 | 3/3 | 45/60 |
| 1.3 | 3/3 | 3/3 | 30/60 |

去除空白行和行首尾空白後比較文本。字數只計 Unicode Han 字元，排除歌名、段落標題，包含重複副歌。0.7、seed 123 多出四行副歌。只有一個主題，未評分可唱性或語意，未設定預設溫度。實驗控制項只在測試中指定。下一步建議 M03-10 Top-K。

## 2026-12-28 · M03-08 · Ollama 請求相容性

從 aa8c2a0 建立 feature/ollama-request-options。OllamaClient 新增帶 options 的多載，原有呼叫仍送四欄。模擬 HTTP 測試驗證完整六欄、部分設定含零值、全空省略、前後兩次無參數請求一致，以及 system 和 prompt 不變。

mvn clean test 共 30 項，29 通過，預設略過的 LiveLyricsTest 另行執行通過，三語既有請求均取得非空白歌詞。npm run build 成功。未測自訂參數的實機效果或瀏覽器操作。下一項提案為 M03-09 Temperature。

## 2026-12-28 · M03-07 · 生成參數 DTO

從 1973213 建立 feature/ollama-options。新增 OllamaOptions 與 OllamaOptionsTest。三項測試涵蓋全空、部分欄位含零值、完整六欄 JSON。測試數值僅為範例。未設定產品預設值、範圍或改動實際請求。

mvn clean test 共 29 項，28 通過，實機生成依設定略過。npm run build 成功。未測瀏覽器與模型參數效果。下一步建議 M03-08 串接 OllamaRequest，驗證未提供選項時仍維持舊格式。

## 2026-12-28 · M03-06 · Builder 單元測試

從 33ca992 建立 feature/lyrics-prompt-builder-tests。新增 LyricsPromptBuilderTest，三語各測模板規則與多行輸入隔離。未修改應用程式、提示詞或相依套件。

在 backend 執行 mvn clean test "-Dtest=LyricsPromptBuilderTest" 單獨通過 6 項，測試類別耗時 0.124 秒，未啟動 Spring 或呼叫模型。完整 mvn clean test 共 26 項，25 通過，實機生成依設定略過。前端 npm run build 成功。未測瀏覽器或模型輸出品質。M03 第一階段完成，下一項提案為 M03-07 OllamaOptions。

## 2026-12-28 · M03-05 · 三語提示詞

從 ad50936 建立 feature/multilingual-lyrics-prompts。保留四欄請求，改以 SongLanguage 選取本地化角色、段落及句長規則。HTTP 測試確認三語 JSON，而且同語言下更換素材不會改寫 system。

沿用「雨後的希望」案例，LiveLyricsTest 共四輪，每輪三語皆回 200 且有歌詞。前兩輪英文曾在副歌重複同一句或多出一段，調整為四句不同、副歌僅在第二與第四段。最後兩輪使用相同版本，未固定種子。

末輪繁中 2383 ms，五段各四句但均為七字。英文 1570 ms，段落與副歌順序正確，無 Markdown，部分句子偏短。日文 1984 ms，已用日文標題與段落名，Cメロ 有五行。未逐句核驗音節或拍數。結果顯示仍需 M03-27 的輸出檢查。

mvn clean test 共 20 項，19 通過，獨立執行的實機測試預設略過。npm run build 成功。未測瀏覽器。建議 M03-06 補上獨立 Builder 單元測試。

## 2026-12-28 · M03-04 · 分離固定規則與歌曲條件

從 9b2e6b9 建立 feature/separate-lyrics-prompts。保留前端四欄 API。模擬上游收到的 JSON 顯示含指令、引號與換行的主題只進入 prompt，system 保持相同，stream 為 false。

LiveLyricsTest 單獨通過，沿用 M03-01 的三語條件。三筆 HTTP 200，人工檢查均有五段各四句及重複副歌。繁中 84557 ms（含暖機），部分句子仍偏短。英文 14400 ms，仍帶 Markdown。日文 2291 ms，較基準多了段落標示與重複副歌，但標示沿用中文。各語僅一次，未固定種子，無法推論穩定改善或效能差異。

mvn clean test 共 17 項，16 通過，已獨立跑過的實機測試預設略過。npm run build 通過。未測瀏覽器或模型對注入指令的抵抗能力。建議 M03-05 調整角色、段落名稱與各語長度規則。

## 2026-12-28 · M03-03 · 提示詞組裝

從 ce2f915 建立 refactor/lyrics-prompt-builder。LyricsService 委派 LyricsPromptBuilder.build，沿用原提示詞、DTO 與 API。LyricsServiceTest 在重構前後以相同英文請求比對送至模擬 Client 的完整文字與回傳映射，兩次均通過。

mvn clean test 共 16 項，15 通過，實機生成依設定略過。npm run build 成功。未測瀏覽器或實機生成品質。下一步建議 M03-04 分離 system 與 prompt，屆時需同步調整單一提示詞的測試預期。

## 2026-12-28 · M03-02 · 請求驗證

從 9ec9d01 建立 feature/lyrics-input-validation。LyricsRequest 集中驗證四欄，Controller 移除重複檢查，Vue 即時提示超長輸入。保留自訂曲風。上限暫按主題、曲風、情緒的描述需求設為 200、50、100 碼點，詳見[架構](ARCHITECTURE.md)。

後端 mvn clean test 共 15 項，14 通過，實機測試 1 項略過。缺欄、null、空白、超長和未知語言均回 400，模擬上游呼叫次數未增加。三語邊界值回 200，既有 502 與恢復測試通過。前端 npm run build 通過。未測瀏覽器互動與真實模型生成。下一步建議 M03-03 分離提示詞組裝。

## 2026-12-28 · M03-01 · 歌詞 API 基準

從 50d4d65 建立 feature/lyrics-api-baseline。維持原 Prompt、四欄請求及應用程式。新增 LyricsApiTest 與 LiveLyricsTest，重跑方式見 [README](../README.md)。

實測 Ollama 0.40.26、qwen3:4b-instruct（0edcdef34593），ollama ps 顯示 100% GPU、Context 4096。固定主題「雨後的希望」、流行音樂、溫暖且充滿盼望，依序改變 language。三筆均回傳 200、預期模型及非空白歌詞。以下為單次 HTTP 往返耗時與人工檢視。

| 語言 | 毫秒 | 觀察 |
|---|---:|---|
| 繁體中文 | 85627 | 含模型冷啟動，服務日誌顯示啟動 44.59 秒。五段各四句，副歌重複，橋段有短於八字的句子。 |
| English | 2624 | 五段各四句，副歌重複，標題及段落帶 Markdown。 |
| 日本語 | 2118 | 五段各四句，歌名標籤為中文，無段落標籤，未重複副歌。 |

每語僅一次且模型載入狀態不同，不能推論語言效能差異。實機測試單獨執行通過。隨後 mvn clean test 共 8 項，7 通過、0 失敗、1 項實機測試依設計略過。npm run build 成功。

模擬測試走完整 Spring HTTP 路徑。主題、曲風或情緒空白各回 400 且未呼叫上游。上游 503、無效 JSON、null、未完成、空白結果各回 502，恢復有效回應後均回 200 且模型和歌詞映射正確。未中斷真實 Ollama，未測實際斷線、逾時或瀏覽器操作。下一步建議 M03-02 驗證語言及長度。

## 2026-12-28 · DOC-01 · 文件交接

基準為 main 的 9380ea3，工作分支 docs/project-handover。更新 AGENTS.md、README.md 並建立七份 docs 文件。未修改應用程式、設定或相依套件。

- M01 已有前後端與 Proxy。系統 API 回傳固定資料，無法據此推斷模型健康狀態。
- M02 已有同步歌詞生成流程、逾時及基本回應檢查。先前人工異常與恢復測試缺乏可重現紀錄。
- M03 僅有內嵌提示詞與三語選項。尚缺語言驗證、獨立 Builder、生成參數、模板管理與內容評估。重新生成時會清除舊結果。

### 本次驗證

| 項目 | 結果與限制 |
|---|---|
| backend 執行 mvn clean test | 沙箱無法建立 Maven 本機倉庫，經授權重跑成功。僅 contextLoads 1 項，失敗、錯誤及略過均為 0。JVM 提示動態載入代理程式。 |
| frontend 執行 npm run build | Vite 8.4.3 建置成功，轉換 31 個模組。沒有前端測試腳本。 |
| 未執行 | 瀏覽器操作、API 整合、實機三語生成、斷線恢復及 GPU 量測。 |

下一步建議核准 [M03-01](TASKS.md)，先保存四欄請求的成功與失敗案例，再重構提示詞。
