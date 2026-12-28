# M04-06 · 三語結構化歌詞實機驗收

2026-12-28 · 批次 `e5a14ec1-712b-4184-9e9a-3c9c41f0db5b` · 本機 qwen3:4b-instruct · lyrics-structured 1.0.0 · Schema 1.0.0

## 驗收結論

三語各 3/3 回 HTTP 200。九例均通過嚴格 JSON、Schema、非空白、五段順序、每段四行及副歌逐行比對。九筆 done_reason 均為 stop，截斷 0/9。回傳的模型、模板標頭、Schema 版本、歌詞和統計均已核對。繁中僅 13/60 行達到 8–12 個漢字，另 47 行過短。這是離線品質指標，不阻擋草稿。

## 原始量測摘要

依請求順序，時間單位為毫秒。輸入及輸出為 Ollama 回報的 prompt_eval_count 與 eval_count。速度為輸出 Token 每秒。HTTP 欄含本機請求與回應反序列化，取整數毫秒。

| 案例 | HTTP | 載入 | 提示處理 | 輸入 | 輸出 | 速度 | 繁中達標 |
|---|---:|---:|---:|---:|---:|---:|---:|
| rain-zh-Hant | 87118 | 45524.4 | 31729.8 | 184 | 292 | 30.88 | 0/20 |
| rain-en | 14933 | 14.1 | 11569.4 | 182 | 327 | 100.06 | — |
| rain-ja | 2771 | 16.5 | 14.2 | 183 | 266 | 99.43 | — |
| station-zh-Hant | 3156 | 19.6 | 19.9 | 191 | 306 | 100.56 | 5/20 |
| station-en | 3397 | 8.0 | 14.3 | 189 | 331 | 99.89 | — |
| station-ja | 3088 | 8.3 | 14.0 | 190 | 297 | 99.64 | — |
| stage-zh-Hant | 3103 | 21.8 | 19.5 | 187 | 298 | 99.95 | 8/20 |
| stage-en | 3586 | 19.8 | 14.8 | 185 | 347 | 99.58 | — |
| stage-ja | 2890 | 23.6 | 14.0 | 186 | 275 | 100.22 | — |

全批 HTTP 中位數 3,156 ms。首筆載入 45.52 秒、提示處理 31.73 秒，第二筆提示處理 11.57 秒。第三至九筆 2.77–3.59 秒。期間另有回歸測試執行，這批數字不宜作為獨立效能基準。

## 與 M03 對照

已逐一核對 [M03 固定九例](LYRICS_STRUCTURE_REPORT.md) 批次 `e4fc0187-805e-44e0-a4ed-963193bb5504` 的模型標籤和請求欄位。兩批均用 lyrics-baseline-v1，temperature 0.7、topK 20、topP 0.8、seed 42、numPredict 512、numCtx 4096。

| 指標 | M03 純文字 | M04 結構化 |
|---|---:|---:|
| 段序、各段四行 | 9/9 | 9/9 |
| 副歌一致 | 8/9 | 9/9 |
| 繁中達標 | 6/60（10%） | 13/60（21.7%） |
| 截斷 | 0/9 | 0/9 |
| 輸入 Token 合計 | 2,769 | 1,677 |
| 輸出 Token 合計 | 1,880 | 2,739 |
| 輸出速度中位數 | 99.98 | 99.89 |

[另批 M03 效能報告](LYRICS_PERFORMANCE_REPORT.md) 的預熱九例中位數為 2.36 秒，量測條件不同。模板、輸出格式和執行時間均有改變，無法單獨歸因於 Schema。每例只跑一次，未評估實際語種正確性、可唱性、英文音節、日文拍數或長期穩定度。

## 重跑與判讀

先確認 127.0.0.1:11434 已提供模型。在 backend 目錄使用 PowerShell 執行以下命令，測試會啟動隨機本機連接埠並依序呼叫真實端點。

```powershell
$previous = $env:RUN_STRUCTURED_EVALUATION
try {
    $env:RUN_STRUCTURED_EVALUATION = 'true'
    mvn "-Dtest=LiveStructuredLyricsTest" test
} finally {
    $env:RUN_STRUCTURED_EVALUATION = $previous
}
```

每例寫入 target/structured-study/批次識別碼，僅保存固定請求、版本、分類、統計及繁中逐行漢字數。測試以 MockitoSpyBean 呼叫真實 Client 一次，從同一回應重新驗證以辨識 502 原因，不重送推論。分類優先判定上游及截斷，再看 JSON、Schema 和第一個語意錯誤。缺少可用外層回應會使測試失敗。對無效歌詞正確回 502 可以通過 HTTP 契約測試，生成成功率須另看 outcome 為 PASS 的比例。
