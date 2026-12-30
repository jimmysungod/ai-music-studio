# M08 音樂驗證引擎驗收報告

2026-12-30 在 Windows 以 `ea8c72f` 為程式基準。[契約](M08_VALIDATION_CONTRACT.md) V01–V12 離線驗收全部通過。M08-07 僅更新文件，沒有更動程式、依賴或測試。

## 執行結果與重跑方式

| 工作目錄 | 指令 | 結果 |
|---|---|---|
| backend 暫存副本 | `mvn -o clean test` | 649 項，633 通過，16 略過，失敗與錯誤均為 0 |
| frontend | `node --test` | 21 項全部通過 |
| frontend | `npm.cmd run build` | 成功產出 dist |
| frontend | `node scripts/check-lyrics-recovery.mjs` | 無頭 Edge 在 390 與 1280 像素寬度皆通過歌詞、和弦、旋律快照、版面、導覽與恢復檢查 |

為保留歷史報告，將 backend 的 pom.xml、src、scripts、.mvn 複製至新暫存目錄的 backend，並在同層放置 docs。Maven 離線模式需要本機已有相依套件。以 target/surefire-reports 的 TEST-*.xml 核對略過原因。瀏覽器腳本使用此次建置的頁面，攔截 fetch 模擬 API，需在建置後執行。

## 驗收證據

下表引用[後端測試](../backend/src/test/java/com/aimusic/backend/)及其 validation 子目錄。案例數與測試方法數沒有一對一關係。B 代表 [MusicValidationBaselineTest](../backend/src/test/java/com/aimusic/backend/MusicValidationBaselineTest.java)。

| 案例 | 已核對行為 | 通過的測試類別或方法 |
|---|---|---|
| V01 | 4/4 草稿第 2 個事件首次超量，全段 24 格、超出 8 格 | B.draftCountsAllEventsButGenerationStopsBeforeLaterPitchError、MeasureTest |
| V02 | 生成驗證在 /measures/0/events/1/steps 停止，預期 16、實際 20，後續音高錯誤不覆蓋首錯 | B 同上、MelodyValidatorTest.firstOverflowStopsBeforeInvalidPitch |
| V03 | 6/8 和弦容量 6、實際 7，定位第二個 units。旋律容量 12、實際 11，定位 events | B.compoundMeterKeepsChordUnitsAndMelodyStepsSeparate |
| V04 | 無效低音在請求端回 400、含 /progression 且未呼叫上游。模型端回 502、無前綴 | MelodyApiTest.rejectsInvalidConditionsBeforeCallingModel、ChordApiTest.invalidGeneratedBassIsAnUnprefixedGatewayError |
| V05 | 八拍號的和弦交界分別檢查結束、起音、延音及關聯和弦 | B.chordBoundarySeparatesReleaseOnsetAndSustain、MelodyParserTest.checksEveryPossibleOnset |
| V06 | 允許完整休止小節接音符，全休止回 EMPTY_MELODY，休止不產生提示 | MelodyParserTest.resetsOffsetsAndAllowsAnEntireSilentMeasure、MelodyValidatorTest、MelodySpellingTest |
| V07 | B#3 可建議 C4，Cb4 低於 60 時回報 59，G#9 超過 MIDI 上限 | MelodySpellingTest、MelodyValidatorTest、MelodyParserTest.keepsWrittenOctavesAtTheRangeBoundary |
| V08 | Db 大調中 C#4 可建議 Db4，正確拼寫不重複建議。兩者同為 MIDI 61，v1 保留原拼寫且無多餘警告 | MelodySpellingTest、MelodyApiTest.preservesWrittenPitchInFlatKey |
| V09 | 相同快照重驗，調外音先於強拍非和弦音，沒有累積或重排 | MelodyParserTest.repeatsTheSameSnapshotWithoutLeakingOrReorderingWarnings |
| V10 | 拒絕重複鍵、浮點整數、尾隨資料與額外欄位，保留根路徑及 ~、/ 轉義 | ChordProgressionContractTest、MelodyParserTest、StrictMusicJsonTest |
| V11 | 模擬逾時 504、空回應及截斷 502、成功 200。保留警告順序，隱藏上游內容 | ChordApiTest、MelodyApiTest、ChordGenerationServiceTest、MelodyGenerationServiceTest、前端 Node 測試 |
| V12 | 2/2 和弦請求可通過，旋律入口回 UNSUPPORTED_METER | B.equalCapacityDoesNotMakeCutTimeASupportedMelodyMeter |

## 略過清單與風險

以下 15 個測試類別共 16 項因環境變數未設定而略過。每個變數對應一項，沒有計入通過數。

| 測試類別 | 未設定變數 |
|---|---|
| LiveChordGenerationTest | RUN_LIVE_CHORDS |
| LiveContextTest | RUN_CONTEXT_STUDY |
| LiveLyricsEvaluationTest | RUN_LYRICS_EVALUATION、RUN_TEMPERATURE_COMPARISON |
| LiveLyricsPerformanceTest | RUN_LYRICS_PERFORMANCE |
| LiveLyricsTemplateComparisonTest | RUN_TEMPLATE_COMPARISON |
| LiveLyricsTest | RUN_LIVE_LYRICS |
| LiveMelodyGenerationTest | RUN_LIVE_MELODIES |
| LiveMelodyKeyStudyTest | RUN_LIVE_MELODY_KEYS |
| LiveNumPredictTest | RUN_NUM_PREDICT_STUDY |
| LiveSeedTest | RUN_SEED_STUDY |
| LiveStructuredLyricsTest | RUN_STRUCTURED_EVALUATION |
| LiveTemperatureTest | RUN_TEMPERATURE_STUDY |
| LiveTopKTest | RUN_TOP_K_STUDY |
| LiveTopPTest | RUN_TOP_P_STUDY |
| LyricsStructureReportTest | LYRICS_EVALUATION_RUN |

本次未驗證真實 Ollama、模型品質、GPU 效能或既有歌詞評估資料的報告產生。瀏覽器只涵蓋 Edge 兩種寬度，未驗證真實前後端串接或其他瀏覽器。內部拼寫建議仍不公開。M09 樂譜轉換與 M10 顯示播放均未納入本次驗收。
