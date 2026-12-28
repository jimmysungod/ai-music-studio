# M04-01 · 結構化歌詞契約 v1

## M04-03 離線重跑

保留 backend 與 docs 相鄰目錄。在 backend 執行 `mvn "-Dtest=StructuredLyricsContractTest" test`，相依已快取時可加 `-o`。繁中樣本來自本頁第一個 JSON 程式碼區塊，英文與日文在 backend/src/test/resources/lyrics-v1。37 項涵蓋三語正例、7 個解析反例、22 個 Schema 反例、4 個語意反例與 1 個原文及不可變性案例。

Java 已實作內層歌詞解析與驗證。[模型輸出 Schema](../backend/src/main/resources/schema/lyrics-v1.schema.json) 採 Draft 2020-12。

## M04-04 模擬上游

在 backend 執行 `mvn "-Dtest=StructuredLyricsServiceTest" test`。11 項測試涵蓋請求、截斷、異常、恢復與舊流程。[三語實機結果](M04_LIVE_REPORT.md) 另列。

## M04-07 Vue 驗證

在 frontend 依序執行 `node --test test/lyricsApi.test.js`、`npm run build`、`node scripts/check-lyrics-recovery.mjs`。最後一項使用無頭 Edge 和模擬 fetch，檢查三語標題、五段共二十行、純文字預設、切換格式、失敗保留、取消和重試。測試資料沿用後端英文樣本。

## M04-05 HTTP 整合

執行 `mvn "-Dtest=LyricsApiTest" test`。本機 Spring Boot 使用模擬 Ollama。成功回應附加 X-Lyrics-Template-Id 與 X-Lyrics-Template-Version。缺欄與參數異常回 400，上游或歌詞驗證失敗回 502。以下為請求範例。

    POST /api/lyrics/generate/structured
    Content-Type: application/json

    {"theme":"末班船","genre":"民謠","mood":"溫暖","language":"繁體中文"}

## 模型回應範例

以下是 Ollama 外層 response 字串解碼後的完整物件。歌名與歌詞僅作合約測試，行內不含段落標題。

```json
{
  "title": "末班船",
  "sections": [
    {"type":"verse","lines":["碼頭的鐘慢了半拍","你把船票摺成小山","遠方汽笛吹散人群","雨落進空空的茶碗"]},
    {"type":"chorus","lines":["等一盞燈浮出海面","等一封信寫到明天","若你還記得這座港","就把微光留在窗前"]},
    {"type":"verse","lines":["渡口的貓睡在長椅","我將圍巾借給夜晚","最後一班船離了岸","口袋還有兩顆橄欖"]},
    {"type":"chorus","lines":["等一盞燈浮出海面","等一封信寫到明天","若你還記得這座港","就把微光留在窗前"]},
    {"type":"bridge","lines":["潮水退回舊的石階","月亮爬過生鏽欄杆","我在背面寫下歸期","讓紙船替我先靠岸"]}
  ]
}
```

## API 邊界

- 保留 POST /api/lyrics/generate、原提示詞與 LyricsResponse。lyrics 仍為字串，沿用 generation 的省略條件和截斷提示。既有 Vue 預設流程不切換。
- POST /api/lyrics/generate/structured。沿用 LyricsRequest 的 theme、genre、mood、language 與可選 temperature、topK、topP、seed、numPredict、numCtx，沿用範圍、空值與省略規則。使用獨立結構化模板，將 Schema 物件傳入 format，維持 stream=false。
- 成功回 200。Java record 為 StructuredLyricsResponse(String model, String schemaVersion, StructuredLyrics lyrics, GenerationStats generation)、StructuredLyrics(String title, List<LyricSection> sections)、LyricSection(String type, List<String> lines)。lyrics 直接放上述物件。model 取自已驗證的外層回應，schemaVersion 由 Java 固定為 "1.0.0"，generation 沿用原條件並省略 null。模型無權填寫這三個欄位。模板版本獨立管理。
- 三語共用英文段落代碼，顯示端依送出時的 language 和主歌出現次序產生標題。保留陣列順序與重複副歌。破壞性變更另訂新版契約。

## 驗證順序與驗收案例

每列須有獨立測試。以範例為正例，每個反例只改一個條件。

| 層次 | 輸入與預期 |
|---|---|
| 請求 | 缺必填條件或參數越界回 400，不呼叫 Ollama |
| 上游 | 連線、逾時、非成功 HTTP、空白 model 或 response、done 非 true、done_reason 為 length 均回 502，即使片段可解析也拒絕。原因缺漏或未知時繼續完整驗證，截斷狀態維持未知 |
| JSON | 嚴格解析單一物件。拒絕 Markdown 圍欄、重複鍵、尾隨資料及截斷 JSON，不自動修補 |
| Schema | 根物件與段落禁止額外欄位。缺欄、null、數字代替字串、空字串、換行、未知類型、段數非五或每段行數非四均拒絕。先查原始型別再映射 DTO |
| Java | 歌名及每行 strip 後不得空白。依序為 verse、chorus、verse、chorus、bridge。第二與第四段逐行 strip 後完全相同，保留原文。交換首尾段或修改一行副歌均拒絕 |
| 品質 | 繁中每行 8 至 12 個漢字作離線指標。短句仍可通過。語言、音節、押韻、拒答語意和可唱性另評，結構正確不代表品質合格 |
| UI | JSON、Schema、Java 驗證失敗均回 502，沿用既有安全錯誤格式，不回傳原始內容。失敗、取消、過期回應不得覆寫作品。只接受最新成功結果作候選，由使用者選用，不自動重試或回退純文字 |
| 回歸 | 舊端點四欄、六選項、截斷及錯誤契約保持不變。新端點用三語各三例記錄通過率、延遲與失敗層次，實機品質與固定案例分開報告 |

## 取捨

獨立端點多維護一條路由，能避免同一欄位在舊客戶端變成物件。固定位置亦可用 prefixItems 描述，但 Java 檢查次序便於與副歌比較集中測試。M04-03 採用 networknt 3.0.9，詳見 ADR-029。
