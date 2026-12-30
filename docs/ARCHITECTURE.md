# 系統架構

## M10 ABCJS 顯示與播放

App 提供頁籤狀態。useScorePlayback 在使用者啟動時恢復 AudioContext，renderMelody 讀取 ABCJS 單聲部事件，依 QPM 轉成 PCM。暫停記錄音訊時鐘偏移，繼續時重建一次性來源。切頁、換稿、停止使工作編號失效並釋放來源，卸載關閉環境。

ScorePanel 統一追蹤轉換與排譜進度，焦點在提交或取消按鈕時才於 DOM 更新後轉交。ScoreView 透過外層容器縮放既有 SVG，以 viewBox 推算最小閱讀寬度，限制捲動區高度為 65vh。換稿重設比例與捲動位置，頁籤以 v-show 保留閱覽狀態。

melodyApi 保存實際送出的請求與驗證後的原旋律副本。MelodyGenerator 將成功快照傳給 ScorePanel。useScore 管理 QPM、10 秒逾時、取消與工作編號。scoreApi 驗證回應版本和 ABC 文字邊界，ScoreView 在 DOM 掛載後按需載入 abcjs，清除舊 SVG 並通知父層。曲目物件只存在本機 shallowRef。

[M10 契約](M10_ABCJS_CONTRACT.md) 的 AbcScoreController 接收原始 JSON。AbcScoreRequestParser 嚴格檢查外層及速度，AbcScoreService 透過 AbcScoreInput 重驗請求與旋律，交給 AbcConverter。InvalidAbcScoreException 保存完整位置與比較值。HTTP 分類由 Controller 處理。此流程沒有 Ollama 或儲存相依。

## M09 ABC 整曲文字轉換

[AbcConverter.convert](../backend/src/main/java/com/aimusic/backend/abc/AbcConverter.java) 使用呼叫內的 StringBuilder 組裝六行表頭、逐節內容、小節線與檔尾 LF。只在所有小節完成後回傳 String，未對外串流。詳見[使用方式與驗收](M09_ACCEPTANCE.md)。

AbcTimeline 將和弦起點換成小節內格數，輸出不可變片段清單。片段保留事件索引、原事件、起點、長度、可選和弦與連結旗標。AbcMeasureWriter 組合音高、休止、長度及連結線，委由 AbcChordWriter 依三和弦轉位產生標籤。驗證器與編碼器共用 PitchClass.fromSpelling。

AbcKeySignature.accidentalFor 由五度圈索引求出各字母的調號記號。AbcPitchWriter 每小節建立一個實例，按原稿順序處理 Pitch，以 EnumSet 保存本小節須明示記號的字母。拆分片段仍須逐片呼叫 write，跨小節另建實例。

依[轉換契約](M09_ABC_CONTRACT.md)，AbcScoreInput.parse 透過既有 MelodyParser 重驗請求及旋律，綁定不可變資料與 Tempo。AbcHeaderWriter.write 以 AbcKeySignature 查詢調號，輸出六行文字。AbcConversionException 保留轉換專屬代碼與路徑。ABCJS 尚未接入。

## M08 音樂驗證引擎

[M08 驗收報告](M08_ACCEPTANCE.md)列出共用規則與 v1 介面的回歸證據。契約中的通用介面草圖僅供設計參考。

MelodyValidator 在和聲警告之後附加 MelodySpelling 的內部建議。規則只檢查 NOTE，依指定調性的音階級數選擇字母，保留升降記號的正負偏移以推算書寫八度。Pitch.isEnharmonicWith 複驗 MIDI 相同且拼寫不同。MelodyParser 在 v1 映射前排除 SUGGESTION，原稿與警告順序不變。

ChordProgressionValidator 與 MelodyValidator 使用 validation/core/MeasureRules.checkCount 檢查小節數。每小節建立獨立 Capacity，和弦以拍號分子為容量，旋律以分子乘以 16 / 分母計算格數。先驗低音或音高與音域，再呼叫 add，結尾以 finish 檢查不足。和弦首錯經 V1DiagnosticMapper.toChord 轉回既有例外。

MelodyValidator 回傳 ValidationResult<Melody>。Rejected 僅含首錯。完整旋律通過後，MelodyHarmony 依事件順序建立調性、強拍與延音診斷，主位置屬於 MELODY，相關和弦位置屬於 REQUEST。MelodyParser 將 Accepted 的原稿與提示或 Rejected 的錯誤轉為 v1 格式。

validation/core 以 Code 決定嚴重度，依文件來源區分容量單位。呼叫端提供不可變快照，Accepted 複製提示並依首次出現順序去重，Rejected 只保留一筆錯誤。V1DiagnosticMapper 隔離傳輸型別，MelodyParser 透過它將元件相對路徑加上請求前綴。StrictMusicJson 使用 Location.escape 轉義單一欄位名稱。

依[驗證契約](M08_VALIDATION_CONTRACT.md)，M06 與 M07 透過相容映射共用診斷、位置與容量規則。保留 M05 分數時值及草稿報告。HTTP 分類仍由 Controller 和 Service 處理。拼寫建議暫限內部，既有 API 與前端格式不變。

## M07 單聲部旋律驗證

ChordGenerator 持有最近成功的和弦稿。chordApi.readProgression 分開保存顯示資料及 request、progression 副本。MelodyGenerator 使用 useMelody 管理音域與請求，melodyApi 將快照送到 POST /api/melodies/generate，檢查回應版本、事件、時值、音域與警告位置後才更新畫面。和弦及旋律的等待時限均為 200 秒。取消等待不保證終止後端推論。

MelodyPromptBuilder.prepare 接受已驗證的 MelodyRequest。模板 melody-structured 1.2.0 將逐小節節奏候選 allowedSteps 放入使用者提示，並與 format 共用。accentSteps 沿用 MelodyMeter 的強拍定義，tones 僅列出音域內可用的和弦音。MelodySchema 依書寫八度篩選音域，再以固定長度的 prefixItems 限制各事件時值。使用者提示保留 JSON 資料，與和弦提示共用 contextJson。每小節從零起算，將 units 乘以 16 / denominator 得到和弦格數，使用左閉右開的 startStep、endStep。Prepared 封裝 GenerationPrompt 和 MelodySchema.forGeneration 產生的 format，供 OllamaClient.generate 使用。

[旋律契約](M07_MELODY_CONTRACT.md) 的兩份 Schema 位於 backend/src/main/resources/schema。MelodyParser 與 ChordProgressionParser 共用 StrictMusicJson。前者重用後者驗證和弦稿，保留和弦警告。MelodyValidator 將事件轉成 M05 音樂物件並檢查音域和小節容量。MelodyHarmony 按十六分音符格比對調性與和弦，回傳警告及事件位置。

MelodyGenerationService.generate 接收已驗證的 MelodyRequest，經提示組裝、OllamaClient 呼叫與截斷檢查後，交由 MelodyParser 依原請求驗證。成功回傳實際模型、Java 指定的 Schema 版本、旋律及旋律警告。和弦警告保留在請求快照。

MelodyController 處理 POST /api/melodies/generate，將原始 JSON 交給 MelodyParser.parseRequest。請求無效時直接回傳 400。生成或輸出驗證失敗回傳 502，逾時回傳 504。三種錯誤共用 MelodyApiError。

## M06 和弦生成服務

DiatonicTriads.forKey 由音階的第 i、i+2、i+4 個音建立候選，跨八度循環取值。ChordPromptBuilder 將根音、性質與三種低音寫進 system。ChordSchema 依 Chord.contains 建立 42 組根音與性質的低音限制，按時值位置深複製。此限制與調性無關，調外音仍可送到驗證器產生警告。

App.vue 使用 v-show 切換歌詞、和弦與系統資訊，元件持續掛載。ChordGenerator.vue 保存輸入、進行中的工作與上次驗證成功的結果。chordApi.js 經 Vite 代理呼叫 POST /api/chords/generate，核對回應結構與小節容量，依低音相對根音的半音距顯示轉位。調外標記取自 Java 回傳的 warnings。畫面保留送出當時的設定，只接受目前工作的結果。

ChordUnitPatterns 依拍號分子產生合法時值組合，同一份清單供提示與 ChordSchema.forGeneration 使用。生成格式在獨立副本固定小節數及每個和弦的 units。回應解析仍使用通用 v1 契約和獨立語意檢查。

ChordController 接收 POST /api/chords/generate，將原始 JSON 交由 ChordProgressionParser.parseRequest 驗證，依錯誤來源選擇 HTTP 狀態碼與 ChordApiError。

ChordGenerationService.generate 使用 ChordPromptBuilder.prepare 將已驗證的 ChordRequest 轉為 GenerationPrompt 和 format。ChordSchema 從 classpath 載入兩份 Schema，提供獨立副本給提示組裝與解析器。服務透過 OllamaClient 呼叫上游，拒絕截斷結果，再交由 ChordProgressionParser 驗證。ChordGenerationResponse 保存上游模型名稱、本機 Schema 版本、和弦與警告。

[資料契約](M06_CHORD_CONTRACT.md) 將和聲與旋律分開，按小節對齊。ChordProgressionParser 以 Jackson 嚴格解析，再用 NetworkNT 驗證結構。請求轉成調性、拍號與小節數，回應轉成不可變的和弦清單。ChordProgressionValidator 檢查小節數、轉位、容量與調內音，失敗回報首個 ChordDiagnostic，成功回傳進行與警告。

## M05 音樂領域

`Tempo` 是固定速度值物件，沿用 `TimeSignature.capacity()` 及 `Measure.validate().totalDuration()` 分別計算容量與實際秒數。時間換算不依賴 AI、播放引擎或輸出格式。

ChordQuality 定義大、小三和弦的半音偏移。Chord 保存根音、性質與低音，依半音位置驗證低音並判斷轉位。chordSemitones() 固定依根音、三音、五音回傳，未指定實際八度、排列或時值。Chord 獨立於單聲部 MusicalEvent，尚未接入 AI、HTTP 或播放流程。

Mode 保存相對主音的七個半音偏移。MusicalKey 以主音 PitchClass 與 Mode 表示調性。scaleSemitones() 依音階順序列出相對 C 的位置，contains(PitchClass) 比對半音位置，不驗證音名拼寫或自動修改調外音。尚未接入 AI 或 HTTP。

PitchClass 保存無八度的音名與升降記號。Pitch.toPitchClass() 移除八度，PitchClass.atOctave(int) 以指定的記譜八度建立 Pitch，沿用 MIDI 範圍驗證。semitone() 提供 0–11 的半音位置，供調性與後續和弦計算。

MusicalEvent 是單聲部的 sealed interface，僅允許 Note 與 Rest。兩個 record 透過 duration() 提供正時值，只有 Note 提供 pitch()。事件不保存起點，依序累加時必須包含休止符。

TimeSignature 保存原始拍號，capacity() 回傳一個完整小節的 NoteDuration。拍號本身不推斷重音或速度。

Measure 保存拍號和不可變的單聲部事件清單。validate() 依序累加全部音符及休止符，產生 Measure.Validation，包含狀態、容量、總時值、差額和第一個超拍事件序號。小節在作品中的位置由未來的上層模型提供。尚未接入 AI、API 或畫面。

NoteDuration 是純 Java record，以 BigInteger 保存全音符的正分數，實作 Comparable。時值與拍號、速度及輸出解析度分離。小節起點可為零，日後需用獨立的位置表示法。

com.aimusic.backend.music 的 NoteName、Accidental 和 Pitch 為純 Java 型別，獨立於歌詞 DTO、Spring 和 Ollama。Pitch 建立時驗證實際音高，提供 MIDI 編號與同音異名判斷。尚未串接 HTTP 或生成流程。[音樂領域模型](M05_MUSIC_DOMAIN.md) 中的歌詞對齊、和聲與旋律時間軸、ABC 和 MIDI 檔案轉換仍待實作。

## M04 結構化歌詞

StructuredLyricsService 透過 StructuredLyricsPromptBuilder 建立 lyrics-structured 1.0.0 模板與四欄 user，沿用 LyricsOptionsMapper。OllamaClient 以 stream=false 呼叫 /api/generate，結構化請求另帶 LyricsSchema.definition() 物件。服務拒絕 length 後才解析內層歌詞。StructuredLyricsResponse 使用上游 model、Java 指定的 schemaVersion 及驗證後的 lyrics。指定 numPredict 或 numCtx 時才附加 generation。舊流程省略 format，仍可顯示截斷片段。

StructuredLyricsParser 使用獨立 JsonMapper 拒絕重複鍵與尾隨內容。StructuredLyricsValidator 先以 networknt 驗證 [Schema](../backend/src/main/resources/schema/lyrics-v1.schema.json)，解析器再映射不可變 DTO，交回驗證器檢查空白、段序及副歌。InvalidLyricsException 只帶固定原因代碼。兩個元件由 Spring 管理。

StructuredLyricsController 提供 POST /api/lyrics/generate/structured，詳見[契約與驗收案例](M04_LYRICS_CONTRACT.md)。LyricsGenerator 保存送出時的格式與語言。StructuredLyrics.vue 依該語言顯示歌名、五段標題和逐行文字。Vue 插值會將模型輸出視為文字。

## 現行歌詞流程

LiveLyricsPerformanceTest 單獨啟用時在 HTTP 計時前查詢 Ollama 模型載入狀態。每輪保存首筆、九例與末筆的請求、版本、時間及 GenerationStats，不保存作品。lyrics-performance.mjs 依指標排除缺值，另列缺值數。詳見[效能報告](LYRICS_PERFORMANCE_REPORT.md)。

測試端 LyricsTemplateComparison 從 Builder 取用正式繁中模板，僅在測試中建立候選 GenerationPrompt。LiveLyricsTemplateComparisonTest 透過 OllamaClient 生成兩版並記錄原文、選項與結構報告。候選版未註冊於正式列舉，HTTP API 無法選取。見[模板比較](LYRICS_TEMPLATE_REPORT.md)。

溫度比較沿用 LiveLyricsEvaluationTest，以獨立環境變數啟用。LyricsEvaluationCases.temperatureComparison 只改 temperature。每份結果附加 Java 結構報告，compare-lyrics-temperature.mjs 核對跨組請求與模板再按語言彙整。詳見[比較報告](LYRICS_TEMPERATURE_REPORT.md)。

離線 LyricsStructureReportTest 讀取既有批次並呼叫無狀態的 LyricsStructureValidator.validate。Report 保存歌名、段序、行數、副歌、繁中字數與逐行問題。詳見[結構報告](LYRICS_STRUCTURE_REPORT.md)。此流程不介入線上生成，不修改歌詞。

測試端另有[三語評估流程](LYRICS_EVALUATION.md)。LyricsEvaluationCases 提供九個固定請求，LiveLyricsEvaluationTest 經本機 Spring HTTP 呼叫 Ollama。每輪獨立目錄，每案一份 JSON，將回應標頭的模板參照與請求、結果一併保存。既有六項參數研究仍沿用原格式。

LyricsPromptTemplate 各自持有不可變的 TemplateRef(id, version)。LyricsPromptBuilder 將實際選用的參照放入 GenerationPrompt。LyricsService.generateWithTemplate 回傳內容與參照，LyricsController 寫入 X-Lyrics-Template-Id 和 X-Lyrics-Template-Version 成功回應標頭。原 generate 方法仍只回傳 LyricsResponse。版本不送入 Ollama，原始 JSON 不變。

實驗直接呼叫 Client 時從 prompt.template() 取值，經 HTTP 時由 EvaluationSample.templateOf 讀取標頭。六項參數研究的樣本與版本 JSON 依完整檔名配對。報告與樣本位於 target，並非永久儲存。舊版本模板文字透過相應 Git 提交查閱。

三語 system 模板以各語言描述共通的創作條件。曲風引導用詞和節奏，情緒透過主題相關的場景與動作呈現。民謠和搖滾僅作示例，其他曲風仍由模型解讀。繁中引導自然語序與韻腳，英文強調詞重音與斷句，日文強調助詞位置與拍數。這些指引不保證輸出合規。

面板的 resetOptions 刪除六個草稿欄位，切回自訂並透過 publishOptions 發出空設定與空錯誤。父元件保留歌曲資料和結果，直到使用者再次生成。重設本身不發送 HTTP 請求。

frontend/src/config/lyricsPresets.js 定義三組抽樣參數。LyricsOptionsPanel 初始為空白自訂。selectMode 只覆寫三個抽樣欄位，沿用 publishOptions 驗證全部欄位。選自訂保留目前數值，手動修改任一欄也切回自訂。模式名稱不進入 API。

LyricsOptionsPanel.vue 使用原生 details 收合，reactive 保留六欄草稿。options-change 事件提供已填的 temperature、topK、topP、seed、numPredict、numCtx 或錯誤訊息。LyricsGenerator 在送出時合併合法參數，收合後仍檢查錯誤。清空欄位即省略，溫度和種子為 0 時仍傳送。

1. LyricsGenerator.vue 用 shallowRef 保存目前請求與上次成功結果。僅目前請求能更新結果、錯誤和忙碌狀態。取消、200 秒逾時或卸載時先解除請求，再中止 fetch。同步後端可能繼續推論。lyricsApi.js 檢查 HTTP、JSON、非空歌詞與模型名稱及可空的截斷旗標，成功才替換結果。結果只保留在元件生命週期內。
2. frontend/src/api/lyricsApi.js 預設使用 POST /api/lyrics/generate，結構化模式改用 /api/lyrics/generate/structured。兩者共用傳輸與錯誤處理，格式不放入請求內容。結構化結果檢查版本、截斷、歌名、段序、行數與副歌。開發時 Vite 在 5173 將 /api 轉送至 8080。正式部署須另設轉送。
3. Spring 反序列化時由 LyricsRequest 的精簡建構子去除首尾空白。四欄必填，theme、genre、mood 分別最多 200、50、100 個 Unicode 碼點。language 僅接受繁體中文、English、日本語（區分大小寫）。建構失敗回傳 400，不進入 LyricsController。Vue 也會提示主題與情緒超長。
4. LyricsService 呼叫 LyricsPromptBuilder.build(request) 取得 GenerationPrompt。SongLanguage 辨識語言，LyricsPromptTemplate.forLanguage 選取固定的 system 模板。Builder 只將四欄條件格式化到 user。三語均要求純文字、五段各四行，第二與第四段重複相同副歌。Java 內部可用 fromId 精確查詢 lyrics-zh-Hant、lyrics-en、lyrics-ja。空值或未知識別碼拋出 IllegalArgumentException。HTTP 仍以 language 選取模板。
5. OllamaClient 將 GenerationPrompt.system 映射到 system、user 映射到 prompt，加上 model 和 stream=false。透過 OllamaConfig 建立的 RestClient 向 localhost:11434 的 POST /api/generate 送出 JSON。預設 qwen3:4b-instruct，連線逾時 5 秒，讀取逾時 180 秒。
6. OllamaResponse 嚴格檢查 model、response 的 JSON 字串型別與 done 布林型別。Client 檢查回應存在、done 為真且兩字串非空白。Service 回傳 model、lyrics。若指定 numPredict、numCtx 任一欄或 done_reason 為 length，附加 generation 統計。length 標記截斷、stop 標記未截斷，缺漏或未知原因標記 null。Vue 保留片段並提示截斷。Controller 將上游連線失敗、讀取逾時、HTTP 錯誤及無效回應映射為 502。使用者請求驗證失敗仍回 400。尚無線上歌詞結構驗證。

App.vue 載入時呼叫 GET /api/system/status 和 GET /api/system/info。兩者均為固定值，aiStatus 固定為 NOT_CONNECTED。Pinia 與 Router 已註冊，路由表為空，只有範例 counter store。歌曲尚無持久化。

## 相依基準（9380ea3）

- backend/pom.xml 使用 Java 21、Spring Boot 4.2.0，包含 Web、DevTools、Test 及 Maven Plugin。Wrapper 指定 Maven 3.10.2。
- frontend/package-lock.json 鎖定 Vue 3.5.47、Pinia 4.1.0、Vue Router 5.7.1、Vite 8.4.3、plugin-vue 6.1.1、vite-plugin-vue-devtools 8.2.1。
- 模型及位址見 backend/src/main/resources/application.properties。覆寫方式見[啟動說明](../README.md)。

## 規劃邊界

M03-08 已將 OllamaOptions 接入 OllamaRequest。後端呼叫 OllamaClient.generate(prompt, options) 可在原有四欄之外傳送巢狀 options。temperature、topP 使用 Double，topK、seed、numPredict、numCtx 使用 Integer。JSON 欄名依序對應 temperature、top_p、top_k、seed、num_predict、num_ctx。未指定或六欄全為 null 時省略整個 options，部分指定時只傳有值的欄位，包含零值。

LyricsRequest 支援頂層選填 temperature（0 到 2）、topK（1 到 100 的整數）、topP（大於 0 且不超過 1）、seed（0 到 2147483647 的整數）、numPredict（1 到 1024 的整數）及 numCtx（1024 到 16384 的整數）。LyricsOptionsMapper 映射至 options 的 temperature、top_k、top_p、seed、num_predict 和 num_ctx。未填或 null 的欄位不傳送，零值保留，全空時 LyricsService 呼叫 generate(prompt)。Prompt 內容不受影響。Vue 依進階設定送出四至十個欄位。

GenerationStats 轉換 prompt_eval_count、prompt_eval_duration、load_duration，缺漏或負值以 null 表示。實機測試另讀本機 /api/ps、nvidia-smi 與 JVM 作業系統資訊，這些記憶體資料不會公開於歌詞 API。

| 語言 | 段落順序 | 每行創作目標 |
|---|---|---|
| 繁體中文 | 主歌一、副歌、主歌二、副歌、橋段 | 8–12 個中文字，不計標點 |
| English | Verse 1、Chorus、Verse 2、Chorus、Bridge | 6–10 個音節，重音自然 |
| 日本語 | Aメロ1、サビ、Aメロ2、サビ、Cメロ | 8–14 拍（モーラ），自然斷句 |

上述規則由提示詞引導。Java 離線驗證段落與繁中句長，純文字端點保留原行為。PostgreSQL、ABCJS、ABC 與 MIDI 尚未整合。
