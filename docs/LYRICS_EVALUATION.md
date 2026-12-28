# 三語歌詞評估指南

## 固定案例 lyrics-baseline-v1

[案例定義](../backend/src/test/java/com/aimusic/backend/LyricsEvaluationCases.java)每組使用相同的中文輸入，僅切換輸出語言與對應模板。ID 後綴 zh-Hant、en、ja 對應繁體中文、英文、日文。三組情境的主題、曲風與情緒同時改變，不能拿組間差異推論單一變因的影響。

| ID 前綴 | 主題 | 曲風 | 情緒 | 人工觀察重點 |
|---|---|---|---|---|
| rain | 雨後的希望 | 流行音樂 | 溫暖、充滿盼望 | 雨後景象如何帶出希望，副歌能否凝聚主題 |
| station | 在末班車站與老朋友道別 | 民謠 | 不捨、平靜 | 場景與友情是否具體，敘事口吻是否自然 |
| stage | 演出失敗後再次走上舞台 | 搖滾 | 緊張、堅定 | 失敗與重返舞台的轉折，動詞和節奏的力度 |

固定 qwen3:4b-instruct，temperature 0.7、topK 20、topP 0.8、seed 42、numPredict 512、numCtx 4096。這組設定沿用平衡模式與先前實驗條件。相同種子仍可能因模型檔或執行環境不同產生差異。變更案例或基準參數時更新套件識別碼，保留原始紀錄。

## 重跑與保存

在 backend 目錄執行離線檢查。第二段需先啟動本機 Ollama 並備妥模型，會發出九次生成請求。

```powershell
.\mvnw.cmd test "-Dtest=LyricsEvaluationCasesTest"
```

```powershell
$env:RUN_LYRICS_EVALUATION = 'true'
try { .\mvnw.cmd test "-Dtest=LiveLyricsEvaluationTest" }
finally { Remove-Item Env:RUN_LYRICS_EVALUATION }
```

每輪產生 `target/lyrics-evaluation-study/<runId>/<caseId>.json`，保存案例集、完整請求、模板 ID 與版本、回傳模型、歌詞及生成統計。每輪複製一份[空白評分表](LYRICS_SCORECARD.csv)，將資料夾名填入 runId，從 template 複製 id、version，從 result.generation 讀取 truncated。每位評審使用獨立副本。執行 clean 前將整輪輸出和評分表另存至 target 外的本機資料夾，避免提交含個資的作品。

## 評分規則

### Temperature 比較

在 backend 目錄以獨立 PowerShell 執行。這會呼叫本機 Ollama 27 次，三組都重新生成。平常的九例指令保持原用途。

```powershell
$env:RUN_TEMPERATURE_COMPARISON = 'true'
try { .\mvnw.cmd test "-Dtest=LiveLyricsEvaluationTest#comparesTemperature" }
finally { Remove-Item Env:RUN_TEMPERATURE_COMPARISON }
```

從 EVAL 輸出取得本輪 UUID。以該 UUID 替換下方的 RUN_ID。第二個目錄是可選的歷史九例批次，若未保留請省略最後一個參數。

```powershell
node scripts/compare-lyrics-temperature.mjs target/temperature-comparison-study/RUN_ID target/lyrics-evaluation-study/e4fc0187-805e-44e0-a4ed-963193bb5504
```

每案 JSON 在批次下依 0.3、0.7、1.0 分目錄，附有 Java 驗證器輸出的 report。比較腳本檢查 27 個檔案的模型、案例、請求與模板一致性，列出各案、分語言與整組指標。歷史比較只核對 0.7 組歌詞全文。詳見[首輪溫度比較](LYRICS_TEMPERATURE_REPORT.md)。

### 繁中模板比較

在 backend 目錄執行下列指令。本機 Ollama 會依三個繁中案例、兩個版本、兩輪順序共生成 12 份結果。候選模板限測試使用。每案保存實際 system 與 user、請求、版本、歌詞、模型、統計及 Java 結構報告。將最後一行指令的 RUN_ID 換成 REPORT 輸出的批次 UUID。

```powershell
$env:RUN_TEMPLATE_COMPARISON = 'true'
try { .\mvnw.cmd test "-Dtest=LiveLyricsTemplateComparisonTest" }
finally { Remove-Item Env:RUN_TEMPLATE_COMPARISON }
node scripts/compare-lyrics-templates.mjs target/template-comparison-study/RUN_ID
```

第一張表與彙總表採原始結構驗證，第二張表僅供診斷，允許段落標題尾端多一個頓號。samePairs 計算同版兩輪歌詞完全一致的情境數。詳見[首輪模板比較](LYRICS_TEMPLATE_REPORT.md)。

### 三語生成效能

在 backend 目錄執行。離線測試可單獨驗證統計值與缺值處理。

```powershell
.\mvnw.cmd test "-Dtest=GenerationStatsTest"
node --test scripts/lyrics-performance.test.mjs
```

以下實機測試需要本機 Ollama，共送出 11 筆生成請求。使用 PERFORMANCE 行顯示的實際 JSON 路徑取代最後一行的範例路徑。

```powershell
$env:RUN_LYRICS_PERFORMANCE = 'true'
try { .\mvnw.cmd test "-Dtest=LiveLyricsPerformanceTest" }
finally { Remove-Item Env:RUN_LYRICS_PERFORMANCE }
node scripts/lyrics-performance.mjs target/lyrics-performance-study/RUN_ID.json
```

first 和 repeat 使用相同的 rain-zh-Hant，分別位於九例 batch 之前與之後。批次內將相同請求置於中間，減少相鄰重複的影響。每次先以 Ollama /api/ps 檢查目標模型名稱，未能取得狀態時記為 null。此查詢不計入 HTTP 耗時。測試不會卸載模型。API 計時包含本機請求、Spring 處理、模型推論、傳輸及用戶端反序列化，不包含 Spring 啟動或畫面渲染。

分析腳本逐筆列出載入狀態與耗時，僅用 batch 各語言三筆計算中位數、最小值、最大值、有效筆數及缺值筆數。缺值不補零，零值保留，分母為零或缺少生成統計時速度顯示 NA。原始時間單位為奈秒，表格轉換為毫秒。報告位於 target，執行 clean 前請備份。見[實測結果](LYRICS_PERFORMANCE_REPORT.md)。

### 分項記錄

每首一列。空白表示尚未評分，無法判定或不適用填 NA。失敗時在 evidence 記錄原因，保留該列。截斷片段標明 true，另列統計。生成測試只驗證回應與紀錄流程。結構指標可由下方離線測試取得，語言與品質由人工評分。

| 欄位 | 判定方式 |
|---|---|
| title | 首個非空行由「歌名：」、英文 Title 後接半形冒號或「曲名：」開頭，且有非空歌名 |
| sections | 去除行首尾空白後，五個獨立標題與下表完全相符且順序一致，不多不少 |
| lineCounts | 填入各段非空歌詞行數，以斜線分隔。合格為 4/4/4/4/4。無法辨識段落填 NA |
| chorus | 第二與第四段均有四行，去除行首尾空白後逐行相同，保留標點及內部空格 |
| language | 人工核對歌名、標題及歌詞是否使用指定語言，專名可保留原文。繁中另檢查簡體混用 |
| hanInRange、hanTotal | 僅繁中填寫。分子為含 8 至 12 個漢字的行數，分母為所有非空歌詞行數，含重唱副歌，排除歌名和標題。按 Unicode Han 字符計，排除標點 |

title、sections、chorus、language 通過填 1，未通過填 0。英日文音節與拍數可在 evidence 註記疑點，不套用中文字數規則。

| 語言 | 標題順序 |
|---|---|
| 繁中 | 主歌一 → 副歌 → 主歌二 → 副歌 → 橋段 |
| 英文 | Verse 1 → Chorus → Verse 2 → Chorus → Bridge |
| 日文 | Aメロ1 → サビ → Aメロ2 → サビ → Cメロ |

## 離線結構驗證

在 backend 目錄執行，將環境變數換成已保存的批次 UUID。輸入位於 target，執行前請勿 clean。程式逐案核對案例集、請求與模型，缺檔或不符即報錯。完成時會寫入或更新該批次的 `reports/structure.json`，原始 JSON 與評分表維持不變。

```powershell
$env:LYRICS_EVALUATION_RUN = 'e4fc0187-805e-44e0-a4ed-963193bb5504'
try { .\mvnw.cmd test "-Dtest=LyricsStructureReportTest" }
finally { Remove-Item Env:LYRICS_EVALUATION_RUN }
```

測試通過表示報告產生成功。以 cases 下每案的 report 讀取各項結果，布林值轉 1 或 0，lineCounts 依序用斜線連接，空陣列填 NA。han 為 null 時不適用。issues 提供問題類別、段次及原文行號，段次 0 表示首段前。僅完整匹配的段落標題會切段，拼錯的標題可能計入前一段，段序錯誤時需人工複核。參閱[首輪結構報告](LYRICS_STRUCTURE_REPORT.md)。

## 人工品質量表

每項 1 至 5 分，2 和 4 表示相鄰描述之間。先讀輸入和歌詞，再評分。evidence 至少寫一個段落位置與具體理由。可唱性僅評估文字朗讀與換氣，尚未搭配旋律。

| 欄位 | 1 分 | 3 分 | 5 分 |
|---|---|---|---|
| theme | 偏離主題 | 提到主題但缺乏發展 | 具體場景與轉折貫穿全曲 |
| genre | 語氣與曲風衝突 | 部分段落有曲風特徵 | 用詞、句型與節奏一致支撐曲風 |
| mood | 情緒相反 | 主要靠直述情緒 | 動作、意象及轉折自然傳遞情緒 |
| naturalness | 語意難懂或頻繁誤用 | 可理解但偶有生硬語序 | 語意連貫、用語自然 |
| singability | 多處難以斷句 | 個別長句需調整 | 重音、停頓與呼吸位置自然 |

分語言報告成功件數／預定件數、截斷件數、各結構指標通過件數／有效件數。繁中句長用分子合計除以分母合計。人工各項分開報告平均與有效樣本數。分母為零填 NA，另列缺值數及原因。每種語言只有三例，結果用於發現問題，無法代表整體模型品質。
