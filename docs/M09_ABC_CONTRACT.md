# M09-01 · ABC Notation 轉換契約與驗收設計

2026-12-30，設計基準為 `7a14feb`。M09-05 已完成整曲 Java 文字輸出及 [A01–A12 離線驗收](M09_ACCEPTANCE.md)。尚未提供 HTTP 服務。

## 1. 輸入與信任邊界

目標是將同一份已驗證的和弦及單聲部旋律，確定性地輸出為一首 UTF-8 ABC 2.1 文字譜。轉換不呼叫模型，不修改原稿，不採用 M08 的拼寫建議。相同輸入應得到逐位元組相同的文字。

| 現有資料 | 可用資訊及限制 |
|---|---|
| [MelodyRequest](../backend/src/main/java/com/aimusic/backend/dto/MelodyRequest.java) | context 提供 key、meter、measureCount。progression 是重驗過的和弦進行，range 僅供驗證。沒有標題或速度 |
| [ValidatedMelody](../backend/src/main/java/com/aimusic/backend/dto/ValidatedMelody.java) | 含 melody、warnings，沒有請求識別。不可從不同生成批次各取一份拼接 |
| [M06 和弦](M06_CHORD_CONTRACT.md) | 每小節一或兩個三和弦，root、quality、bass、units。沒有指定伴奏音符或配器 |
| [M07 旋律](M07_MELODY_CONTRACT.md) | 1–8 小節，NOTE 含 pitchClass、octave、steps，REST 只有類型與 steps。以陣列順序推算起點 |
| [M05 領域模型](M05_MUSIC_DOMAIN.md) | Pitch 保留原拼寫與書寫八度，Tempo.quarterNotesPerMinute 為正整數。Measure 草稿可不完整，不能直接當成通過驗證的旋律 |

同次生成在後端綁定請求與驗證結果。若日後接受前端或儲存稿，先以 MelodyParser.parseRequest 重驗請求，再以 parse 對該請求驗旋律。不可採信外部 warnings 或已驗證旗標。沿用 [M08 首錯與警告規則](M08_ACCEPTANCE.md)。硬錯誤停止，警告允許輸出。速度由呼叫端明確提供，不從拍號推測。M09-01 不新增 HTTP 端點。

## 2. 讀懂 ABC

參考 [ABC 2.1 標準](https://abcnotation.com/wiki/abc%3Astandard%3Av2.1) 的資訊欄位、音符、休止符、連結線及和弦符號。以下固定格式是本專案的選擇。單一欄位及符號用於教學，不構成完整曲譜。

| 固定順序 | 用途與輸出規則 |
|---|---|
| `X:1` | 單曲編號 |
| `T:Untitled` | 固定標題，避免把未驗證文字帶入指令。日後接入歌曲名稱需另訂跳脫規則 |
| `M:6/8` | 範例。照寫原拍號，禁止約分成 3/4 |
| `L:1/16` | 一格等於十六分音符，長度倍率直接取拆分後的 steps |
| `Q:1/4=120` | 範例。等號右側取 Tempo 的 QPM，複合拍也以四分音符計 |
| `K:Db` 或 `K:Am` | 大調使用主音，天然小調加 m。K 結束表頭，下一行開始正文 |

每個欄位獨占一行，UTF-8 無 BOM，LF 換行。每小節正文一行，片段間及終止線前各一個 ASCII 空格，一般小節以 `|` 結尾，最後一節改用 `|]`。檔尾單一 LF。數字採 ASCII 十進位，不受語系影響。沒有額外空白行、外部指令、歌詞、配器或第二聲部。

### 調號與書寫音高

- 首版限定七降至七升的傳統調號。大調按五度圈為 Cb、Gb、Db、Ab、Eb、Bb、F、C、G、D、A、E、B、F#、C#。對應自然小調為 Ab、Eb、Bb、F、C、G、D、A、E、B、F#、C#、G#、D#、A#。索引減 7 即升降數。升號順序 F C G D A E B，降號順序反向。超出表列的合法 M07 調性回報轉換限制，不自動移調或改成等音調。
- 以原始字母及書寫八度編碼。第 4 八度用大寫，第 5 八度用小寫。低於 4 在大寫後加 4 減八度個逗號，高於 5 在小寫後加八度減 5 個撇號。例如 C3 是 `C,`，C4 是 `C`，C5 是 `c`，C6 是 `c'`。B#3 在 C 大調寫成 `^B,`，不可從 MIDI 60 反推為 C4。
- 升、降、還原分別以前綴 `^`、`_`、`=` 表示。每小節起始依調號省略相符的記號。一旦某字母偏離調號，該次及本小節後續同字母一律明示實際記號，包含不同八度及拆分片段。跨小節重置。這會增加提示記號，可減少讀譜器對臨時記號作用八度的差異。M10 仍須實測顯示與播放。
- 和弦符號內使用 # 與 b，不套用旋律臨時記號。大三和弦只寫根音，小三和弦加 m。以 Chord.inversion 判斷原位，轉位才接斜線及原低音拼寫，例如 `"Dm/F"`。標籤緊接在片段之前，來源限通過驗證的結構化欄位。

### 時間軸、時值與連結線

沿用 MelodyMeter 的 2/4、3/4、4/4、5/4、6/8、7/8、9/8、12/8。每小節從 0 重新計算，先以整數換算。每個和弦的格數為 units × (16 ÷ 分母)，兩條時間軸都須剛好填滿分子 × (16 ÷ 分母)。不使用秒數或浮點數對齊。

1. 依序建立和弦與事件的左閉右開區間。每個和弦起點都放一個標籤，包括相鄰同名和弦。若起點剛好是事件終點，標籤屬於下一事件。
2. 在事件內部的和弦切換點先切段。NOTE 跨界仍只起音一次，REST 也要切段以承載標籤。段長為正，禁止產生零長片段。
3. 每段依序取不超過剩餘格數的最大值，候選為 24、16、12、8、6、4、3、2、1，均為基本或單附點時值。長度 1 省略數字，其餘附在音高或休止符 `z` 後。只在和弦起點的首片段加標籤。
4. 同一 NOTE 除最後一片外均加尾碼 `-`，所有片段保留相同書寫音高。不同事件即便同音也不連結。REST 從不加連結線。每片保留來源事件指標、起點及格數供測試，這些資料不寫入 ABC。每個原事件的片段總長必須等於輸入。
5. 例子為 6/8 拍，和弦分配 3、3 單位，起點在第 0、6 格。若事件長度為 8、4 格，首事件分為 6 與 2 格，第二和弦貼在第 6 格。若首事件是音符，兩片相連。若是休止，兩片分別寫成 `z6` 與 `z2`。

## 3. Java 轉換元件

套件 [com.aimusic.backend.abc](../backend/src/main/java/com/aimusic/backend/abc/) 不需啟動 Spring 或 Ollama。AbcScoreInput.parse(parser, requestJson, melodyJson, tempo) 先拒絕缺值，位置依序為 /request、/melody、/tempo。空白或格式錯誤的 JSON 由 MelodyParser 處理。AbcHeaderWriter.write(input) 回傳含末尾 LF 的表頭，空快照位置為根。AbcKeySignature 保存調號符號及有正負號的五度圈索引。每小節以該調號建立 AbcPitchWriter，write(Pitch) 只產生音高符號。AbcMeasureWriter.write(input, index) 以零起算的小節索引輸出片段，閉合小節線留給整曲轉換器。

| 元件 | 單一職責 |
|---|---|
| AbcScoreInput | 綁定同次驗證的 context、progression、melody 與 Tempo，限制由驗證邊界建立不可變快照 |
| AbcHeaderWriter | 核對調號、拍號、速度並依固定順序輸出欄位 |
| AbcTimeline | 建立小節片段、和弦起點、事件位置與連結旗標，不組字串 |
| AbcPitchWriter | 依調號與每小節獨立狀態編碼音高，禁止跨請求共用可變狀態 |
| AbcChordWriter | 將三和弦與轉位編碼為標籤 |
| AbcConverter | 協調上述元件，完成全部檢查後一次回傳文字，失敗不回傳部分樂譜 |

外部格式、音域、容量等錯誤維持 M08 原碼及位置。轉換專屬失敗依序為缺資料 `MISSING_INPUT`、調號超出支援範圍 `UNSUPPORTED_KEY_SIGNATURE`、內部時間軸不一致 `TIMELINE_MISMATCH`。位置以輸入快照為根，例如 `/tempo`、`/context/key`、`/melody/measures/0` 或 `/progression/measures/0`。不擴充 v1 診斷列舉，不夾帶模型文字。

## 4. 驗收矩陣

[AbcHeaderWriterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcHeaderWriterTest.java) 已通過 A01–A03、A11 的缺速度及容量錯配檢查，另驗表頭重跑與不可變性。AbcTimeline 在兩條時間軸容量不符時回報 TIMELINE_MISMATCH。

[AbcPitchWriterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcPitchWriterTest.java) 已通過 A04、A05。在 C 大調逐一回讀合法拼寫，涵蓋全部 128 個 MIDI 音高。另測七降至七升的調號預設、跨八度與小節隔離。測試解碼器只讀單一音高。

[AbcConverterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcConverterTest.java) 已通過 A10–A12 整曲檢查，包含原稿保留、錯誤路徑、1–8 小節及交錯轉換。

[AbcTimelineTest](../backend/src/test/java/com/aimusic/backend/abc/AbcTimelineTest.java) 已通過 A06–A09 的單小節檢查，含時值拆分、同音重新起音、重複和弦起點、切分休止、低音拼寫及兩類時間軸錯誤位置。實際播放留待 M10。

| 編號 | 測試輸入 | 預期結果 |
|---|---|---|
| A01 | 6/8、Db 大調、QPM 120 | 表頭逐行符合第 2 節，保留 6/8，Q 使用四分音符 |
| A02 | 八種拍號各一小節 | 依上列順序容量 8、12、16、20、12、14、18、24 格。2/2 由 M07 拒絕 |
| A03 | 兩種調式各 15 個支援調號，另測 G# 大調 | 每個 K 欄及升降數符合表列。G# 大調回 UNSUPPORTED_KEY_SIGNATURE |
| A04 | C3 到 C6 八度錨點、B#3、Cb4、MIDI 0 與 127 | 書寫八度保留，從輸出解讀的 MIDI 與輸入相同 |
| A05 | G 大調中 F#4、F4、F#5，下一小節 F#4 | 各次前綴依序為省略、還原、升、重置後省略。另驗降號調 |
| A06 | 1、3、5、7、13、24 格的獨立時值 | 5 拆 4+1，7 拆 6+1，13 拆 12+1，其餘各一片。音符相連，休止不連 |
| A07 | 6/8 的 3+3 單位與 8+4 格 | 切點與片段符合上例，連結後起音數不變 |
| A08 | 切換點正好等於事件終點，另測切點落在休止內 | 下一事件或第二段休止帶標籤，無零長片段 |
| A09 | 大小三和弦、原位、兩種轉位及同名連續和弦 | 根音、大小調後綴與低音正確，每次和弦起點僅一標籤 |
| A10 | 完整休止小節接合法 NOTE，另驗全段休止、缺拍、非法低音 | 前者成功，其餘沿用 M08 首錯。無部分輸出 |
| A11 | 同音異名建議、調外警告、缺 Tempo、錯配快照 | 保留原音與警告，缺速度明確失敗。外部重驗，內部不一致回 TIMELINE_MISMATCH |
| A12 | 同快照重跑及交錯轉換不同調性 | 完整字串固定、無狀態污染，最後小節線與換行正確，輸入未變 |

單元測試核對元件，整合測試使用已驗證樣本及人工核對的預期完整文字。另以事件起點、格數、音高、標籤位置及起音數檢查語意。ABCJS 對休止標籤、連結線與臨時記號的實際支援留待 M10。和弦標籤不承諾伴奏播放。現有 M07 未提供音節與事件關係，暫不輸出 w 欄，後續依作品版本與音節對照接入，不猜測多語切詞。
