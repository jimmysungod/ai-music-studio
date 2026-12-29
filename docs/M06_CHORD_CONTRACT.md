# M06 · 和弦進行資料契約 v1

M06 已以固定 JSON 驗證[請求 Schema](../backend/src/main/resources/schema/chord-request-v1.schema.json) 與[和弦進行 Schema](../backend/src/main/resources/schema/chord-progression-v1.schema.json)。和弦 API 已串接生成服務，沿用 M04 的兩層回應設計，避免模型重新定義使用者的選擇。

## 1. 請求與責任

由 Java 先驗證請求，再把固定條件交給模型。以下為最小輸入範例。

```json
{
  "key": { "tonic": "C", "mode": "MAJOR" },
  "meter": { "numerator": 4, "denominator": 4 },
  "measureCount": 2
}
```

- 三個欄位及子欄位均必填，拒絕 null、額外欄位和型別轉換。tonic 採下述音名，mode 為 MAJOR 或 NATURAL_MINOR。拍號分子為正 int，分母為 int 範圍內的 2 的非負整數次方。以 MusicalKey、TimeSignature 建立單一調性與拍號。
- 建議每次 1 至 8 小節，每小節 1 至 2 個連續和弦，限制回應長度。上限是首版設計選擇，尚無模型效能實測。速度不影響譜面時值。
- Java 保存原請求。成功回應包含 schemaVersion（Java 指定的字串 "1.0.0"）、model（上游回報）、progression（驗證後的內層物件）和 warnings（無警告時為空陣列）。由使用者選擇保留或修改。

## 2. AI 內層輸出

```json
{
  "measures": [
    { "chords": [
      { "root": "C", "quality": "MAJOR", "bass": "E", "units": 2 },
      { "root": "A", "quality": "MINOR", "bass": "A", "units": 2 }
    ] },
    { "chords": [
      { "root": "G", "quality": "MAJOR", "bass": "G", "units": 4 }
    ] }
  ]
}
```

root 和 bass 使用 A 至 G，可接單一 ASCII # 或 b，保留拼寫，無八度。quality 只接受 MAJOR 或 MINOR。原位重填根音為低音，轉位填三音或五音。七和弦、減三和弦、非和弦低音均超出首版範圍，不自動替換。

units 為正整數，單位是全音符的 1/denominator。每小節起點歸零，依序先記下累計單位再加 units。零起點用整數 0 保存，NoteDuration 只表示正時值。第一小節 C/E 從 0 開始，Am 從 2/4 開始，各佔 2/4。6/8 可分為 3+3，3/4 可分為 1+2，但無法表達兩個各佔 3/8 的和弦。需要更細分割時可改用有理數，代價是增加欄位與約分驗證。

和聲與旋律共用小節座標，分開儲存。每個和弦只計一次時值。首版不支援空白、重疊或跨小節延續記號。相鄰重複和弦允許保留。

## 3. Java 驗證順序

1. 無效請求在呼叫前拒絕。上游逾時、連線失敗、截斷、空白或格式錯誤沿用 M04 的失敗處理，不交付部分進行。
2. 嚴格解析單一 JSON，拒絕重複鍵、尾隨內容及隱式轉型。依 Schema 核對欄位、拼寫、整數範圍及陣列大小。另比對 measures.size() 與請求 measureCount。Schema 無法單獨保證符合請求。
3. 將音名拆為 NoteName 與 Accidental。以 Chord 建構子驗證低音，按半音等價判斷。以 long 累加 units，首次超量立即回報，結尾不足指向該小節。每小節總和必須等於分子。
4. 比較全部和弦成員與調內半音集合。若有調外音，每個和弦只提醒一次，保留原拼寫與轉位。硬錯誤拒絕整份結果，不補拍或改調。

以下為已解析欄位的 Java 核心示例。呼叫端負責結構檢查、定位及將建構子錯誤映射為 INVALID_BASS。每小節檢查一次容量，每和弦檢查一次調外音。

```java
static void checkCapacity(TimeSignature meter, List<Integer> units) {
    long total = 0;
    for (int value : units) {
        if (value <= 0) {
            throw new IllegalArgumentException("INVALID_UNITS");
        }
        total += value;
        if (total > meter.numerator()) {
            throw new IllegalArgumentException("MEASURE_OVERFLOW");
        }
    }
    if (total != meter.numerator()) {
        throw new IllegalArgumentException("MEASURE_UNDERFULL");
    }
}

static boolean needsWarning(MusicalKey key, PitchClass root, ChordQuality quality, PitchClass bass) {
    Chord chord = new Chord(root, quality, bass);
    return !key.scaleSemitones().containsAll(chord.chordSemitones());
}
```

## 4. 驗收案例

以下各列獨立修改第二節的輸出範例。診斷包含 code、path（從零起算的 JSON Pointer），數量錯誤另附 expected 與 actual。畫面序號從 1 起算。

| 修改 | 預期處理 | path |
|---|---|---|
| 原樣 | 通過，無警告 | — |
| 移除第二小節 | MEASURE_COUNT_MISMATCH，預期 2、實際 1 | /measures |
| 第一小節新增第三個和弦 | Schema 拒絕 | /measures/0/chords |
| 首個 quality 改為 DOMINANT7 | Schema 拒絕 | /measures/0/chords/0/quality |
| 首個 bass 改為 D | INVALID_BASS | /measures/0/chords/0/bass |
| 第二個 units 改為 3 | MEASURE_OVERFLOW，預期 4、實際 5 | /measures/0/chords/1/units |
| 末個 units 改為 3 | MEASURE_UNDERFULL，預期 4、實際 3 | /measures/1/chords |
| 末個 root 和 bass 同改為 D | OUT_OF_KEY 警告，D 大三和弦含 F#，仍可採用 | /measures/1/chords/0 |

## 5. 交接

ChordProgressionParser.parseRequest 將外部音名轉成 MusicalKey，回傳供內部使用的 ChordRequest。parse 接收模型內層 JSON 和已驗證請求，成功回傳 ValidatedProgression，失敗拋出 InvalidChordException。diagnostic() 提供首個問題，INVALID_JSON 的根路徑為空字串，INVALID_SCHEMA 使用驗證器回報的實例位置，INVALID_METER 指向分母。缺欄位可定位到父物件。整數欄位另拒絕 2.0 等浮點表示，避免隱式轉型。

## 6. M06-03 提示與請求組裝

ChordPromptBuilder.prepare 接收已驗證的 ChordRequest，回傳提示和獨立的 format JSON 物件。M06-10 將模板 chords-structured 升至 1.2.0。system 包含調內三和弦候選、三個低音選項與 Java 計算的 allowedUnits，prompt 使用第一節的請求 JSON。沿用 OllamaClient 的 POST /api/generate，stream 為 false，未提供 options 時省略該欄位。

候選依音階順序列出六個大小三和弦，略過減三和弦。每個位置的生成格式允許全部 21 種根音拼寫和兩種性質，bass 必須與該組合的根音、三音或五音同音。調外和弦仍依原規則提示。詳見[品質比較](M06_CHORD_QUALITY.md)。

format 使用輸出 Schema 副本。root 與 bass 各有 21 種合法拼寫，measures 長度等於請求小節數。每小節以 anyOf 列出候選陣列，prefixItems 和 const 固定各位置的 units。分子 1 至 16 列出所有一至兩和弦組合，更大分子只提供整小節、近似均分、首尾各一單位的四種方案，限制生成格式大小。Java 仍驗證全部合法切分，API 和 schemaVersion 維持不變。

於 backend 執行 `mvn "-Dtest=ChordProgressionContractTest,ChordPromptBuilderTest,ChordGenerationSchemaTest" test` 可重跑文件範例、格式及模擬 HTTP 測試。另見[實機複驗](M06_LIVE_CHORDS.md)。

## 7. M06-04 生成服務

ChordGenerationService.generate 接收已驗證的 ChordRequest，每次呼叫一次上游。成功回傳 ChordGenerationResponse。失敗時不交付部分和弦、不自動重試。於 backend 執行 `mvn "-Dtest=ChordGenerationServiceTest" test` 可重跑模擬測試。

| 情況 | 處理 |
|---|---|
| 連線或讀取逾時 | TIMEOUT |
| 連線失敗、上游 HTTP 錯誤 | UPSTREAM_FAILURE |
| 空白、未完成、外層 JSON 解碼失敗 | INVALID_RESPONSE |
| done_reason 為 length | TRUNCATED，優先於內層解析 |
| 內層格式或音樂規則錯誤 | 保留 InvalidChordException 的診斷位置與數值 |
| 有調外音且其餘驗證通過 | 隨完整和弦進行回傳 warnings |

## 8. M06-05 HTTP 契約

向 `POST /api/chords/generate` 傳送第一節的 JSON，Content-Type 為 `application/json`。成功時第二節的物件放在 progression，另附 model、schemaVersion、warnings。執行 `mvn "-Dtest=ChordApiTest" test` 可在 backend 重跑模擬測試。

| HTTP | 語意 | 前端處理建議 |
|---|---|---|
| 200 | 完整有效，可能含 OUT_OF_KEY | 顯示和弦與警告 |
| 400 | 原始請求無效，未呼叫模型 | 依 path 修正輸入 |
| 502 | 上游失敗、截斷、輸出格式或音樂規則錯誤 | 保留原稿，提示生成失敗 |
| 504 | 上游逾時 | 提示使用者決定是否重試 |

上述 400、502、504 共用 code、path、expected、actual。path 為 JSON Pointer，空字串代表根位置，數值不適用時為 null。400 的位置指向請求，502 的音樂診斷指向模型內層輸出。非 JSON 媒體類型由 Spring 回傳 415，不保證使用相同錯誤格式。

例如第二小節少一單位時回傳 502。

```json
{"code":"MEASURE_UNDERFULL","path":"/measures/1/chords","expected":4,"actual":3}
```

## 9. M06-08 瀏覽器呈現

預設 C 大調、4/4、4 小節。提供 21 種主音拼寫、大調與自然小調、2/4、3/4、4/4、5/4、6/8、7/8、9/8、12/8 及 1 至 8 小節。時值直接顯示 units / 拍號分母，例如 6/8 的三個單位為 3/8 全音符。以 Am/C 表示 A 小三和弦第一轉位。警告位置按零起算的 JSON Pointer 對應和弦，畫面小節編號從 1 起算。

在 frontend 依序執行 `node --test`、`npm run build` 和 `node scripts/check-lyrics-recovery.mjs`。最後一項使用 Edge 和模擬 fetch 測試兩個工作區，不需啟動模型。
