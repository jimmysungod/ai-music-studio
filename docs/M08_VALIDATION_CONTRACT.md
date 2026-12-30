# M08-01 · 音樂驗證引擎契約草案

2026-12-30 M08-07 已完成[離線驗收](M08_ACCEPTANCE.md)。下方保留各階段設計與歷史基準，V01–V12 最終證據以驗收報告為準。

2026-12-30 更新。M08-06 已完成 V07、V08 內部拼寫建議。MelodySpellingTest 涵蓋跨八度、MIDI 0 與 127、大小調、調外音、重升降、休止與和聲警告共存。MelodyApiTest 繼續核對 v1 序列化。

2026-12-30 更新。M08-05 已接入 M07。MelodyValidatorTest 補驗 V02、V05–V07 的內部診斷與首錯順序，含音域上下界、非法音高、全休止、跨界和弦關聯及提示順序。V07 的等音拼寫建議留待 M08-06。

2026-12-30 更新。M08-04 已將 MeasureRules 接入 M06。MeasureRulesTest 涵蓋計數、首次超量、跨 int 上限、交錯小節、旋律位置與無效參數。M07 目前僅測試共用規則的旋律單位及路徑，正式接入留待 M08-05。

2026-12-30 更新。M08-03 已實作第 2 節的資料型別與第 4 節的 v1 映射。第 1 節保留重構前基準。MusicRule、MusicValidator 與拼寫規則仍屬提案。嚴重度由 Diagnostic.severity() 取得，拼寫值沿用 Pitch。

2026-12-29，盤點基準為 `69a3247`。第 1 節描述現況，其餘為待實作設計。M08-01 只建立文件，不新增相依、端點或執行期型別。既有 [M05 領域模型](M05_MUSIC_DOMAIN.md)、[M06 和弦契約](M06_CHORD_CONTRACT.md)與 [M07 旋律契約](M07_MELODY_CONTRACT.md)繼續適用。

目標是讓生成與後續編輯共用 Java 規則。AI 提供候選，驗證只讀取一份快照，使用者決定是否修改。通過代表可依既有契約處理，無法保證聽感或記譜偏好。

## 1. 現有驗證與共用邊界

以下 Java 路徑相對於 [backend 主程式](../backend/src/main/java/com/aimusic/backend/)，測試見 [JUnit 目錄](../backend/src/test/java/com/aimusic/backend/)。

| 目前責任 | 現有程式與行為 | M08 處理 |
|---|---|---|
| 音高與和聲 | music/Pitch 保留書寫八度並限制 MIDI 0–127。PitchClass、MusicalKey、Chord 依半音判斷等音、調內音、三和弦成員及轉位 | 重用建構子與成員判斷。保留原拼寫，不從顯示符號反推 |
| 時間與草稿 | music/NoteDuration 使用 BigInteger 約分。TimeSignature 保留拍號。Measure.validate 接受空稿、未滿、超量，回傳完整總量、差額及第一個超量事件。Tempo 負責秒數 | 以分數比較。空稿總量為零，不建立零長 NoteDuration。速度不影響容量 |
| 解析 | validation/StrictMusicJson 共用重複鍵、尾隨資料、整數 token 與 Schema 首錯路徑。ChordProgressionParser 和 MelodyParser 各自轉換例外與 DTO | 保持解析入口，先共用診斷映射。不可直接信任模型或前端快照 |
| 和弦 | ChordProgressionValidator 驗小節數、低音、units 累加與調外音。任一三和弦成員調外時，每和弦提示一次 | 抽取計數與累加判斷。轉位仍由 Chord 判斷 |
| 旋律 | MelodyParser 重驗 context、八種拍號、progression 與 range，並以同名列舉轉譯和弦錯誤。MelodyValidator 驗小節數、音高、音域、steps、全休止 | 改用可窮舉的映射及回歸測試，避免新增代碼時 valueOf 在執行期失敗 |
| 和聲提示 | MelodyHarmony 與 MelodyMeter 以每小節從零起算的十六分音符格判斷強拍、調性與跨界延音 | 保留八種拍號分組、休止符推進及左閉右開區間。不得因提示模板已對齊便移除跨界檢查 |
| 傳輸與呈現 | 兩組 Controller、GenerationService、ApiError 分別處理請求、模型與 HTTP。前端 [chordApi](../frontend/src/api/chordApi.js) 和 [melodyApi](../frontend/src/api/melodyApi.js) 拒絕未知警告 | 保留 v1 欄位及代碼。前端防禦性檢查不取代 Java 驗證 |

### 共用時最容易改變的行為

- 和弦容量是拍號分子，單位是分母音符。旋律容量是分子乘以 16 / 分母，單位為十六分音符格。6/8 分別為 6 和 12。M06 可接受 M07 未支援的拍號，不得在共用層一律換算成格。
- M05 的 firstOverflowEvent 從 1 起算，且總量包含後續事件。M06/M07 首次超量立即停止，actual 是當時的累計值。共用累加器需區分兩者。和弦累計使用 long，保留 M05 的任意精度。
- M07 在累計時檢查超量，最後再用 Measure.validate 判斷不足。共用前先鎖定錯誤順序，不可先掃完全部音高才回報第一個超量。
- 生成用 Schema、音高候選、節奏樣式與 tones 都是生成限制。完整驗證契約仍接受合法的其他節奏及跨界音符。M07-13 的替換僅在測試中使用。

## 2. 共用 Java 介面提案

在 validation 下建立無 Spring、HTTP 或 Ollama 相依的核心。以下為型別草圖，非已發布 API。

```java
interface MusicRule<T> {
    List<Diagnostic> check(T snapshot);
}

interface MusicValidator<I, O> {
    ValidationResult<O> validate(I input);
}

record Location(Document document, String pointer) {}
record Comparison(Unit unit, long expected, long actual) {}
record Diagnostic(Code code, Location at,
                  Optional<Location> related, Optional<Comparison> comparison,
                  Optional<Pitch> suggestion) {}

sealed interface ValidationResult<T> permits Accepted, Rejected {}
record Accepted<T>(T value, List<Diagnostic> notices) implements ValidationResult<T> {}
record Rejected<T>(Diagnostic error) implements ValidationResult<T> {}
```

- I 是已嚴格解析的輸入快照。和弦輸入含 ChordRequest 和 ChordProgression，旋律輸入含已重驗的 MelodyRequest 和 Melody。O 為對應已驗證的原稿。不得持有可變 JSON、整份模型文字或與下一次請求共用累計狀態。
- MusicValidator 固定執行順序，依階段把已具備前置條件的資料交給 MusicRule。單次走訪中的音高、低音及時間累計依事件交錯執行。硬規則回傳空清單或一個 ERROR，提示規則可回傳多筆。空清單表示該規則通過。
- Accepted 必有完整非空值，notices 只接受 WARNING 與 SUGGESTION，集合防禦性複製。Rejected 只含第一個 ERROR，不可含部分稿件或早先警告。所有必填欄位拒絕 null。Optional 僅供內部使用，不直接序列化。
- 比較數值僅適用於可精確表示的整數。Unit 為 MEASURES、CHORD_UNITS、SIXTEENTH_STEPS 或 MIDI。保留 M05 原生分數報告，僅在單位已知且可整除時轉換，不四捨五入。音域錯誤 expected 是最近的合法界限。
- Code 的嚴重度與允許欄位由固定映射決定。當 code、at、related 三者相同，僅保留第一次。同一事件不同代碼或關聯位置應保留。規則回傳順序穩定，不用字串字典序排列事件。
- 以明確編排取代無順序的自動規則掃描。全量錯誤收集可協助未來編輯器，但無效時間軸會衍生誤報，第一版沿用首錯停止。

## 3. 規則、分級與執行順序

| 嚴重度 | Code | 判定與定位 |
|---|---|---|
| ERROR | INVALID_JSON、INVALID_SCHEMA | 解析入口拒絕空白、語法、結構或整數 token 錯誤，保留原解析器首錯位置 |
| ERROR | INVALID_METER、UNSUPPORTED_METER、INVALID_RANGE | 分母不合法、M07 未支援的拍號、音域下限高於上限。先通過各入口 Schema 才判定 |
| ERROR | MEASURE_COUNT_MISMATCH | 指向 /measures，比較預期與實際小節數 |
| ERROR | INVALID_BASS | 低音不屬於三和弦，指向該和弦的 /bass |
| ERROR | INVALID_PITCH、PITCH_OUT_OF_RANGE | 前者超出 MIDI 可表示範圍，後者超出本稿音域。均指向 NOTE 事件，僅後者提供數值比較 |
| ERROR | MEASURE_OVERFLOW、MEASURE_UNDERFULL | 超量指向首次超量的 /units 或 /steps，不足指向 /chords 或 /events 陣列 |
| ERROR | EMPTY_MELODY | 全段沒有 NOTE，指向 /measures。允許單一完整休止小節 |
| WARNING | OUT_OF_KEY | 指向和弦或 NOTE，依半音判斷。和弦警告保留在原稿快照 |
| WARNING | ACCENT_NON_CHORD、HELD_NON_CHORD | 分別檢查強拍起音與跨界持續音，主位置為 NOTE，關聯位置為對應和弦 |
| SUGGESTION | ENHARMONIC_SPELLING（內部） | 只在音高合法、調內且有唯一可表示的調內拼寫時提供替代值，不改原稿 |

### 驗證流程

1. 請求先走各自的嚴格解析入口。M07 依序驗請求外層、context、拍號支援、progression、音域。失敗回 400，不呼叫模型。非 JSON 媒體類型沿用 Spring 415。
2. 服務處理模型外層、逾時與截斷。TIMEOUT 對應 504，UPSTREAM_FAILURE、INVALID_RESPONSE、TRUNCATED 對應 502。這些屬服務錯誤，不加入音樂規則。
3. 內層結果通過 JSON、Schema 與各自整數 token 檢查後才進入音樂驗證。小節數優先。依小節、項目書寫順序，先檢查該項目低音或音高、音域，再檢查累計超量，段內每小節結尾檢查不足。旋律最後檢查全段休止。輸出錯誤回 502。
4. 通過才發布提示。保留原 M06 和弦順序。M07 按小節與事件順序檢查，每個事件先判調性，再依時間檢查和弦。REST 只推進位置。事件佔 [start, end)，end 等於切換點時不與下一個和弦重疊，start 等於切換點時使用新和弦。持續音依它跨入的和弦評估。換和弦不重設強拍。
5. 最後獨立評估拼寫建議。Pitch 保留音名、升降記號與八度，依調號及音階級數偏好選擇可表示的音名，以 Pitch.toMidiNumber 複驗等音。需要重升、重降、具歧義、調外、REST 或無合法八度時不建議。暫限旋律 NOTE。建議可與和聲警告同時存在，不自動改寫、重試或拒絕結果。

## 4. 位置與 v1 相容

Document 限 REQUEST、PROGRESSION、MELODY。位置以同一次驗證快照為準。主位置和關聯位置均使用 JSON Pointer，根為空字串，索引從零起算，欄位內的 ~、/ 依序轉義為 ~0、~1。只在顯示時加一。M05 的 firstOverflowEvent 轉為事件索引時先減一。換稿後不得沿用舊位置。

| 場景 | at | related |
|---|---|---|
| 和弦生成結果第二小節第一個低音 | PROGRESSION /measures/1/chords/0/bass | 無 |
| 同一問題出現在旋律請求 | REQUEST /progression/measures/1/chords/0/bass | 無 |
| 旋律請求的分母 | REQUEST /context/meter/denominator | 無 |
| 第二小節第三個事件跨入第二和弦 | MELODY /measures/1/events/2 | REQUEST /progression/measures/1/chords/1 |

- 巢狀錯誤轉為 REQUEST 時只加一次前綴。原稿的和弦警告仍以 PROGRESSION 為根。旋律成功回應不複製和弦警告。
- v1 保留 ChordDiagnostic、MelodyDiagnostic、ChordApiError、MelodyApiError 與 schemaVersion。錯誤只含 code、path、expected、actual，無比較值時後兩欄為 null。和聲警告的 related 轉為 chordPath。嚴重度、文件來源、單位與拼寫建議留在內部。
- 既有端點不送出新代碼。SUGGESTION 等待獨立版本契約與前端支援。新增 Code 必須明列映射或標為內部專用，不可默默丟棄未知 ERROR。公開錯誤不包含原始模型回應。

## 5. 離線驗收矩陣

下表列出設計時的驗收規格與原有測試，M08-02 的實際覆蓋見表後。除列出的變因外，其他欄位皆符合 v1。

| ID | 輸入或操作 | 預期 | 基準或待補 |
|---|---|---|---|
| V01 | 4/4 拍，M05 三個事件各為 12、8、4 格 | firstOverflowEvent 為 2，整小節共 24 格，超量 8 格 | MeasureTest，補跨層對照 |
| V02 | 同上時值，第三個事件音高超出要求音域但仍在 MIDI 內 | 首錯 MEASURE_OVERFLOW，/measures/0/events/1/steps，16、20 格，不回報第三事件 | MelodyParserTest，補多錯優先序 |
| V03 | 6/8 拍，和弦 units 為 3、4。另測旋律 steps 為 6、5 | 和弦超量 6、7 單位，第二項 /units。旋律不足 12、11 格，指向事件陣列 | ChordProgressionContractTest、MelodyParserTest |
| V04 | 旋律請求內和弦低音無效。同筆和弦作為模型輸出另驗 | 400 帶 /progression 前綴，502 不帶前綴。前者零次模型呼叫 | MelodyApiTest、ChordApiTest |
| V05 | 4/4 拍第 8 格換和弦。測試剛好結束、起音與跨越，跨入音為新和弦外音 | 剛好結束不報延音，剛好起音報 ACCENT_NON_CHORD，跨越報 HELD_NON_CHORD，關聯指向第二和弦 | MelodyParserTest，另覆蓋八種拍號 |
| V06 | 完整休止小節接有音高小節，另測全段休止 | 前者可通過，後者 EMPTY_MELODY。REST 不產生調性、和弦或拼寫提示 | MelodyParserTest |
| V07 | C 大調、MIDI 60–72，分別輸入 B#3、Cb4、G#9 | B#3 等於 C4，可建議 C4。Cb4 為 59，回 PITCH_OUT_OF_RANGE，60、59。G#9 為 128，回 INVALID_PITCH | PitchTest、MelodyParserTest，建議待補 |
| V08 | Db 大調，輸入 C#4，另測相同音高 Db4 | 前者可建議 Db4，後者無建議。兩者 MIDI 均 61，不報 OUT_OF_KEY，v1 回傳保留原拼寫 | 新增拼寫與序列化測試 |
| V09 | 同一強拍事件同時調外且不屬和弦，重跑同一快照兩次 | 先 OUT_OF_KEY 後 ACCENT_NON_CHORD，結果相同、無重複或跨請求累積 | MelodyParserTest，補不變性測試 |
| V10 | 重複鍵、浮點整數、尾隨資料、預期外欄位、錯誤路徑轉義 | 保留既有解析錯誤與首錯位置。測試根路徑及含 ~、/ 的片段 | 兩組 Parser 或 Contract 測試，補轉義 |
| V11 | 上游逾時、空回應、截斷與成功警告 | 保留 504、502、502、200，欄位與警告順序逐一比對，不暴露上游本文 | 兩組 GenerationServiceTest、ApiTest 及前端測試 |
| V12 | 2/2 拍合法和弦請求及同設定旋律請求 | M06 解析接受，M07 以 UNSUPPORTED_METER 拒絕，不能以容量等於 4/4 取代書寫拍號 | 新增跨入口測試 |

### M08-02 · 重構前的行為基準

2026-12-29 以 dddf4d3 的正式程式驗證。下列五個測試類別共 69 項通過，其中新增 21 項。另沿用 ChordProgressionContractTest、MeasureTest、PitchTest 和兩組生成服務測試。可在 backend 執行下列命令重跑五個類別。

```powershell
mvn "-Dtest=MusicValidationBaselineTest,StrictMusicJsonTest,ChordApiTest,MelodyApiTest,MelodyParserTest" test
```

| 案例 | 已驗證行為與測試入口 |
|---|---|
| V01–V03、V12 | MusicValidationBaselineTest 比較 M05 全量與 M07 首錯、同事件音高優先、同和弦低音優先、6/8 的兩種單位及 2/2 的入口差異 |
| V04 | MelodyApiTest.rejectsInvalidConditionsBeforeCallingModel 與 ChordApiTest.invalidGeneratedBassIsAnUnprefixedGatewayError 使用同一 C 大三和弦及無效低音 F，分別回傳 400 與 502 |
| V05–V06 | MusicValidationBaselineTest.chordBoundarySeparatesReleaseOnsetAndSustain 覆蓋八拍號的結束、起音和跨界。MelodyParserTest 檢查所有可能起音位置及連續兩個休止小節 |
| V07–V08 | MelodyParserTest 鎖定 B#3、Cb4 與 G#9 的邊界。MelodyApiTest.preservesWrittenPitchInFlatKey 確認 C#4 和 Db4 均保留原拼寫且沒有額外欄位。內部建議仍待 M08-06 |
| V09 | MelodyParserTest.repeatsTheSameSnapshotWithoutLeakingOrReorderingWarnings 以同一快照交替驗證有警告與無警告的輸出，確認原結果不可變且不累積 |
| V10 | StrictMusicJsonTest 使用測試專用 Schema，核對根錯誤、成功、含 ~ 與 / 的巢狀片段及陣列索引，並以產生的 Pointer 讀回原值。原解析測試涵蓋其餘格式錯誤 |
| V11 | ChordApiTest 與 MelodyApiTest 逐欄比對成功警告與錯誤物件，包含 null、警告順序、HTTP 200 空本文轉 502，以及原有逾時與截斷情境 |

## 6. 建議拆分與完成條件

| 任務 | 交付 | 最低驗收 |
|---|---|---|
| M08-02 | 先補舊行為測試與固定樣本，不改正式碼 | V01–V06、V09–V12 的既有行為可重現，保存錯誤位置、單位及順序 |
| M08-03 | 實作診斷、位置、結果及雙向相容映射 | 所有舊代碼有明確映射。測試空值、不可變性、去重、前綴及錯誤序列化 |
| M08-04 | 抽取共用計數與容量檢查，先接 M06 | V01–V04、V10–V12。和弦升降記號、轉位與大整數累計無回歸 |
| M08-05 | 接入旋律、音域與和聲規則 | V02–V07、V09–V12。八拍號、跨界及全休止對照通過 |
| M08-06 | 新增內部拼寫建議 | V07、V08 加入邊界八度及不支援拼寫案例，驗證 MIDI 不變，v1 無新欄位 |
| M08-07 | 彙整跨模組回歸與相容性報告 | V01–V12 全部有自動化證據。後端完整測試、前端測試與建置、模擬瀏覽器回歸均通過，列出略過項目 |

任務依序提案，核准狀態見 [TASKS](TASKS.md)。實機推論可另作整合驗收，不以隨機輸出的警告數作為確定性規則的正確性門檻。新公開 API、歌曲儲存、編輯器、ABC 與 MIDI 匯出不在本次設計實作範圍。
