# 任務清單

PROPOSED 待核准 → APPROVED 已核准 → IN_PROGRESS 執行中 → IN_REVIEW 待驗收 → DONE 已完成。受阻時標 BLOCKED，記錄原因及恢復條件。P0 優先於 P1，實作時先滿足相依任務。

- DOC-01 · DONE · 更新兩份入口文件、新增七份交接文件，驗證見[進度](PROGRESS.md)。

## M03

01–06 為基準與提示詞，07–15 為模型參數，16–21 為前端，22–25 為模板，26–32 為評估及驗收。建議先核准 M03-01。

| ID | 優先級 | 狀態 | 工作 | 驗收條件 |
|---|---|---|---|---|
| M03-01 | P0 | PROPOSED | 基準測試 | 記錄正常生成、400、502 與既有四欄請求的結果 |
| M03-02 | P0 | PROPOSED | 輸入驗證 | 空白、未知語言及超長輸入有對應錯誤測試 |
| M03-03 | P0 | PROPOSED | LyricsPromptBuilder | Service 委派提示詞組合，既有 API 不變 |
| M03-04 | P0 | PROPOSED | 分離 System 與 User | 檢查送出內容，固定規則與輸入資料分欄 |
| M03-05 | P0 | PROPOSED | 多語規則 | 繁中、英文、日文各有合適的長度及段落規則 |
| M03-06 | P0 | PROPOSED | Builder 單元測試 | 不啟動 Ollama 即可驗證三種語言 |
| M03-07 | P0 | PROPOSED | OllamaOptions | 定義六個選填欄位及型別 |
| M03-08 | P0 | PROPOSED | 擴充 OllamaRequest | 驗證 system、options 序列化，保留舊請求相容性 |
| M03-09 | P0 | PROPOSED | Temperature | 驗證 temperature 指定值及省略行為 |
| M03-10 | P1 | PROPOSED | Top-K | 驗證 top_k 整數映射 |
| M03-11 | P1 | PROPOSED | Top-P | 驗證 top_p 小數映射 |
| M03-12 | P1 | PROPOSED | Seed | 區分指定 seed 與自動抽樣 |
| M03-13 | P1 | PROPOSED | Num Predict | 驗證 num_predict 傳送及截斷情境 |
| M03-14 | P1 | PROPOSED | Context Window | 驗證 num_ctx 並記錄本機記憶體用量 |
| M03-15 | P0 | PROPOSED | 參數測試 | 覆蓋預設、邊界、越界與 JSON 欄位 |
| M03-16 | P1 | PROPOSED | Vue 參數元件 | 收合進階設定仍可用預設值生成 |
| M03-17 | P1 | PROPOSED | 抽樣控制 | 送出溫度、Top-K、Top-P 與畫面一致 |
| M03-18 | P1 | PROPOSED | 資源及種子控制 | 送出 seed、生成上限與上下文設定 |
| M03-19 | P1 | PROPOSED | 預設組合 | 穩定、平衡、創意與自訂可切換 |
| M03-20 | P1 | PROPOSED | 恢復預設 | 重設參數保留主題，展示各欄用途 |
| M03-21 | P1 | PROPOSED | 錯誤與取消 | 取消或失敗保留上一份結果，忽略過期回應 |
| M03-22 | P1 | PROPOSED | 模板管理 | 集中選取模板並處理不存在的模板 |
| M03-23 | P1 | PROPOSED | 語言與創作模板 | 可依語言及創作條件套用規則 |
| M03-24 | P1 | PROPOSED | 模板版本 | 評估紀錄可追溯使用的模板版本 |
| M03-25 | P1 | PROPOSED | 模板測試 | 覆蓋變數替換、缺值和未知模板 |
| M03-26 | P1 | PROPOSED | 評估案例 | 建立固定的三語測試輸入及評分表 |
| M03-27 | P1 | PROPOSED | 歌詞結構驗證 | 能指出缺少歌名、段落或句數錯誤 |
| M03-28 | P1 | PROPOSED | 參數比較 | 固定模板與案例，每次改一項參數 |
| M03-29 | P1 | PROPOSED | 模板比較 | 固定模型、參數與案例，比較不同模板 |
| M03-30 | P1 | PROPOSED | 效能紀錄 | 記錄生成時間、Token 統計及缺值情形 |
| M03-31 | P0 | PROPOSED | 異常與恢復 | 驗證斷線、逾時、空值、格式錯誤及服務恢復 |
| M03-32 | P0 | PROPOSED | 整體驗收 | 核對三語輸出、相容性、回歸測試與文件 |
