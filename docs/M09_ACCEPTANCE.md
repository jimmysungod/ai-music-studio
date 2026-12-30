# M09 · ABC 整曲文字轉換驗收

2026-12-30，以 af3efde 加上 M09-05 的 AbcConverter 與測試執行。[轉換契約](M09_ABC_CONTRACT.md) A01–A12 離線通過。範圍為後端 Java 字串輸出，沒有 HTTP 端點、檔案下載或 ABCJS 播放。

## 使用方式

呼叫端提供既有 MelodyParser、同一份創作的 M07 請求 JSON、內層旋律 JSON 及正整數 QPM。不要傳入模型外層回應。

```java
var input = AbcScoreInput.parse(parser, requestJson, melodyJson, new Tempo(qpm));
String abc = new AbcConverter().convert(input);
```

輸入由 M08 重驗。無效資料沿用 InvalidMelodyException 的首錯。缺少必要資料、調號不支援、時間軸不一致使用 AbcConversionException 的 code 與 path。快照可驗證資料相容性，無法證明同一生成批次。警告保留在快照中，不寫入譜面。標題固定為 Untitled，暫不對齊歌詞。

## 驗收證據

| 測試類別 | 通過 | 覆蓋範圍 |
|---|---:|---|
| [AbcHeaderWriterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcHeaderWriterTest.java) | 31 | 表頭與輸入邊界 |
| [AbcPitchWriterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcPitchWriterTest.java) | 13 | 音高與臨時記號 |
| [AbcTimelineTest](../backend/src/test/java/com/aimusic/backend/abc/AbcTimelineTest.java) | 22 | 時間軸與單小節 |
| [AbcConverterTest](../backend/src/test/java/com/aimusic/backend/abc/AbcConverterTest.java) | 15 | 整曲與錯誤傳遞 |

以上 81 項均無失敗、錯誤或略過。各類別的 a01 至 a12 方法前綴對應下列案例，另有跨案例錯誤檢查。

| 案例 | 實際斷言 |
|---|---|
| A01 | 逐字比對 6/8、Db 大調、120 QPM 的六行表頭 |
| A02 | 八種拍號各自接受正確格數，保留原拍號，2/2 在 M07 拒絕 |
| A03 | 15 對關係大小調的 K 欄與五度圈索引一致，拒絕超出範圍的拼寫 |
| A04 | 書寫八度與同音異名保留，獨立單音解碼涵蓋 MIDI 0–127 |
| A05 | 驗證七降至七升的預設記號、同字母跨八度與下一小節重置 |
| A06 | 1、3、5、7、13、24 格拆分守恆，休止無連結線 |
| A07 | 6/8 的 8+4 格在第 6 格切開，片段起點為 0、6、8，只有首片接續，兩個原事件仍各自起音 |
| A08 | 驗證交界上的新事件、休止內切點、標籤位置與相鄰同音重新起音 |
| A09 | 驗證大小三和弦、原位、兩種轉位及等音低音。a07 同時檢查重複和弦起點 |
| A10 | 逐字比對休止小節接音符的完整文字。全休止、末節不足與非法低音在快照建立時拒絕 |
| A11 | 保留 Db 大調的 C# 拼寫與調外警告。表頭測試涵蓋缺速度及錯配重驗，時間軸測試核對兩類錯誤位置 |
| A12 | 1–8 小節終止線及 LF 正確。交錯轉換不同調性後 UTF-8 位元組一致。a11 另比對原始快照內容 |

## 回歸與限制

| 位置 | 指令 | 結果 |
|---|---|---|
| backend 暫存副本 | `mvn -o clean test` | 730 項，714 通過、16 略過、零失敗與錯誤，已含上述 81 項 |
| frontend | `node --test` | 21/21 通過 |
| frontend | `npm.cmd run build` | 成功 |
| frontend | `node scripts/check-lyrics-recovery.mjs` | 無頭 Edge 在 390 與 1280 像素寬度均通過既有畫面回歸 |

暫存副本與略過環境變數清單同 [M08 驗收](M08_ACCEPTANCE.md)。本次重新核對 Surefire XML，16 項均因缺少選用環境變數而略過，未驗證真實 Ollama、模型效能與歌詞評估報告。瀏覽器使用模擬 API，未載入 ABC。字串與單音測試未經外部整曲解析器驗證。M10 須核對實際排譜、跨界連結線是否重新起音、休止上的和弦標籤、臨時記號及播放時長。
