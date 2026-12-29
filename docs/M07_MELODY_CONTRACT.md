# M07-01 · 單聲部旋律資料契約 v1 草案

使用 `POST /api/melodies/generate`，Content-Type 為 `application/json`。請求採用第一節範例。第二節範例是成功回應中的 `melody`。[本機模型驗收](M07_LIVE_MELODIES.md)已通過兩輪複驗。模板 1.2.0 每小節提供四種對齊和弦的節奏，每組含 2 至 4 個事件。

## 1. 從和弦稿建立請求

```json
{
  "context": {
    "key": { "tonic": "C", "mode": "MAJOR" },
    "meter": { "numerator": 4, "denominator": 4 },
    "measureCount": 1
  },
  "progression": {
    "measures": [
      { "chords": [
        { "root": "C", "quality": "MAJOR", "bass": "E", "units": 2 },
        { "root": "G", "quality": "MAJOR", "bass": "G", "units": 2 }
      ] }
    ]
  },
  "range": { "lowMidi": 60, "highMidi": 72 }
}
```

- [請求外層 Schema](../backend/src/main/resources/schema/melody-request-v1.schema.json) 僅檢查三個必要欄位的容器及 range。context 必須再經 ChordProgressionParser.parseRequest，progression 必須經 parse 與先前的 context 比對。沿用 [M06 契約](M06_CHORD_CONTRACT.md) 的 1 至 8 小節、每小節 1 至 2 個大小三和弦、轉位與容量檢查。前端傳回的資料即使曾經驗證也須重驗。
- context 使用生成和弦當下的設定。Vue 目前將回應轉成顯示資料，後續須在成功時另存原始 progression 與設定快照。不可從顯示文字或現有表單反推和聲。換稿後拒絕舊請求晚到的結果。
- 低限與高限都是含端點的 MIDI 整數，0 ≤ lowMidi ≤ highMidi ≤ 127。允許相等。60 至 72 是測試用例。轉位低音無八度，不受旋律音域限制。
- 首版建議支援現有介面的八種拍號。其他拍號回報 UNSUPPORTED_METER，不改變 M05 與 M06 可接受的拍號。調性、拍號與音域全段固定。先處理完整小節，弱起、跨小節延音、三連音、複音另議。

## 2. AI 內層輸出

```json
{
  "measures": [
    { "events": [
      { "type": "NOTE", "pitchClass": "C", "octave": 4, "steps": 4 },
      { "type": "REST", "steps": 4 },
      { "type": "NOTE", "pitchClass": "G", "octave": 4, "steps": 8 }
    ] }
  ]
}
```

[輸出 Schema](../backend/src/main/resources/schema/melody-v1.schema.json) 為 Draft 2020-12。事件依演奏順序排列，NOTE 必須攜帶單一音名與八度，REST 禁止音高欄位。所有物件拒絕額外欄位。模型不回傳和弦、起點、秒數、MIDI 編號、歌詞或警告，避免多種表示互相矛盾。

- steps 是正整數，每格為全音符的 1/16。音符與休止符都消耗時間。最長 12/8 小節有 24 格，所以每小節至多 24 個事件。實際容量依拍號再驗證。
- pitchClass 保留 21 種拼寫。octave 的結構範圍為 -2 至 9，Java 必須用 Pitch 驗證實際 MIDI。例如 B#-2 與 C-1 均為 0，G9 為 127，G#9 超出範圍。同音異名保留原拼寫。
- 可有全休止小節，全段至少一個 NOTE。休止不繼承前音，不參與音高與和弦成員判斷。連續同音視為重新起音。

## 3. 兩條時間軸

對拍號 n/d，先確認支援，再以整數計算每個和弦單位的格數 16/d。小節容量為 n × (16/d)，和弦格數為 units × (16/d)，旋律格數直接讀 steps。每小節兩條時間軸均從 0 個別累加，不能把兩者相加。用 NoteDuration.of(steps, 16) 建立 Note 或 Rest，交給 Measure.validate() 複核。

兩者皆採左閉右開區間 [start, end)。若事件起點等於舊和弦終點，使用新和弦。只有 max(startA, startB) < min(endA, endB) 才算重疊。長音在換和弦時繼續發聲，不產生新的起音。

| 範例 | 格區間 | 判定 |
|---|---|---|
| C/E、G | [0,8)、[8,16) | 低音 E 不改變 C 大三和弦的成員 |
| C4 | [0,4) | 小節首拍的和弦音 |
| 休止 | [4,8) | 推進時間，不與 G 重疊 |
| G4 | [8,16) | 正好在 G 和弦起點發音 |
| 改成 C4 持續 12 格再休止 4 格 | [0,12)、[12,16) | C4 跨越第 8 格，在新和弦上提示延留音不屬於和弦 |

## 4. 節拍與和聲提示

第一格為主強拍。表中列出建議的強拍與次強拍起點，其他起音視為較弱位置。這是可調整的樂句偏好，尤其 5/4、7/8 有其他合理分組。

| 拍號 | 容量（格） | 分組（分母單位） | 強或次強位置（從 0 起） |
|---|---:|---|---|
| 2/4 | 8 | 2 | 0 |
| 3/4 | 12 | 3 | 0 |
| 4/4 | 16 | 2+2 | 0、8 |
| 5/4 | 20 | 3+2 | 0、12 |
| 6/8 | 12 | 3+3 | 0、6 |
| 7/8 | 14 | 2+2+3 | 0、4、8 |
| 9/8 | 18 | 3+3+3 | 0、6、12 |
| 12/8 | 24 | 3+3+3+3 | 0、6、12、18 |

Java 對每個 NOTE 依序判斷以下條件，警告不阻擋使用者採用。

1. MusicalKey.contains 為假時，每個事件提示一次 OUT_OF_KEY。和弦是否調外與旋律音是否調外分開判斷。
2. 起點落在強或次強位置，且當下 Chord.contains 為假，提示 ACCENT_NON_CHORD。弱位置允許經過音與鄰音，無須僅因非和弦音而警告。換和弦本身不改寫節拍分組。
3. 每個嚴格落在長音內的和弦切換點，若新和弦不含該音，提示 HELD_NON_CHORD。持續跨過重拍不重複套用起音規則。不得自動切斷、移調或替換音符。

## 5. 驗證順序與診斷

1. 先檢查請求。嚴格 JSON 解析拒絕重複鍵、尾隨資料、null、隱式轉型與浮點形式的整數欄位。依序驗證外層、context、拍號、progression、音域。無效請求不呼叫模型。
2. 模型逾時、上游失敗、空白、未完成與 length 截斷沿用 M06 分類。結構驗證通過後再比對小節數，依序驗證每事件的音高、指定音域、累計長度。首次超量即拒絕，未滿在小節末端回報。最後檢查全段是否全休止。
3. 完整旋律才計算警告。HTTP 200 回應含 model、schemaVersion（Java 指定 1.0.0）、melody（第二節物件）、warnings（無警告為空陣列）。和弦原稿既有警告分開保留。
4. 診斷使用 code、path、expected、actual。path 為零起算 JSON Pointer，輸入錯誤含 /context 或 /progression 前綴，生成錯誤相對旋律內層，根路徑為空字串。長度以格為單位，音域錯誤提供最近界限與實際 MIDI。和聲警告另附 chordPath 指向請求和弦。畫面小節與事件序號從 1 起算。
5. HTTP 狀態為 400 請求錯誤、502 生成失敗、504 逾時。三者均回傳 code、path、expected、actual。無位置時 path 為空字串，無數值時使用 null。非 JSON 媒體類型由 Spring 回傳 415。第一個硬錯誤拒絕整份結果，保留原稿，無部分輸出。Schema 與程式驗證不等同於 Ollama 實機相容性。

## 6. M07-02 驗收向量

以下從第一、二節獨立變更。e0 代表 /measures/0/events/0，e2 同理。尚待實作的診斷規則不可計入已通過的程式測試。

| 變更 | 預期結果 | 定位或數值 |
|---|---|---|
| 原例 | 通過，無警告 | 16 格 |
| lowMidi 改為 73 | INVALID_RANGE | /range |
| 旋律上限改 66 | PITCH_OUT_OF_RANGE | e2，預期 66、實際 67 |
| 第一音改為 G#9 | INVALID_PITCH | e0，MIDI 128 |
| 休止符加入 octave，或 NOTE 缺 pitchClass | INVALID_SCHEMA | 該事件 |
| steps 為 0、負數、字串 | INVALID_SCHEMA | 該時值 |
| steps 寫成 4.0 | 嚴格整數檢查拒絕 | e0/steps |
| 旋律小節複製一次 | MEASURE_COUNT_MISMATCH | /measures，預期 1、實際 2 |
| 最後時值改 7 | MEASURE_UNDERFULL | /measures/0/events，預期 16、實際 15 |
| 最後時值改 9 | MEASURE_OVERFLOW | e2/steps，預期 16、實際 17 |
| 全段改成一個 16 格休止 | EMPTY_MELODY | /measures |
| 第一音改 D4 | ACCENT_NON_CHORD | e0，第一和弦 |
| 先休止 4 格、D4 佔 4 格、最後維持 G4 | 無警告 | 弱位置允許調內非和弦音 |
| 最後音改 F#4 | OUT_OF_KEY 與 ACCENT_NON_CHORD | e2，第二和弦 |
| C4 延長至 12 格，末尾休止 4 格 | HELD_NON_CHORD | e0，/progression/measures/0/chords/1 |
| 改 6/8、和弦 units 為 3+3，事件為休止 6 格、G4 佔 6 格 | 通過 | 第 6 格起屬第二和弦，亦為次強拍 |

## 7. 後續邊界

- 歌詞沿用 M04 原文，另以作品版本、段落、行、音節與事件位置建立關聯。一音節可對應多音符，REST 不承載歌詞。編輯後重驗位置。M07-01 不將多語切詞交給模型猜測。
- ABC 轉換保留音名拼寫。L 為 1/16 時長度倍率等於 steps，休止用 z。複合時值的拆分、連結線與升降記號作用域留給 M09。M10 才驗證播放。
- MIDI 建議使用 PPQ 480，每格 120 ticks。休止只推進位置，末尾休止也計入曲長。首例共 1920 ticks，第二和弦起點 960 ticks。秒數由 Tempo 統一換算，不在模型輸出重複儲存。
- M08 再整合跨小節規則。後續需實測輸出長度、動態 Schema 支援度與截斷率。完整分數能表達三連音，但增加欄位與驗證成本，首版保留 M05 分數模型供內部精確換算。
