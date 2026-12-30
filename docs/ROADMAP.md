# V1 路線圖

狀態以[進度紀錄](PROGRESS.md)為準。里程碑順序不代表已授權開發。

| 階段 | 交付與驗收重點 | 狀態 |
|---|---|---|
| M01 | 啟動前後端，透過 Vite 讀取系統資訊 | 已重驗兩個系統 API，狀態值仍為固定資料 |
| M02 | Ollama 生成歌詞，驗證斷線、錯誤及恢復 | 三語實機生成與模擬故障恢復通過 |
| M03 | 分離提示詞、控制生成參數、比較三種語言的品質 | [32 項功能驗收完成](M03_ACCEPTANCE.md)，繁中句長與人工品質仍待改善及評估 |
| M04 | Structured Output 與 JSON Schema，拒絕格式錯誤的輸出 | [8 項功能驗收完成](M04_ACCEPTANCE.md)，句長與可唱性仍需獨立評估 |
| M05 | 建立音符、時值、拍號、小節、和弦與速度模型 | [領域模型驗收通過](M05_MUSIC_DOMAIN.md) |
| M06 | 產生可檢視的和弦進行 | [端到端驗收](M06_BROWSER_ACCEPTANCE.md)與[調性及轉位比較](M06_CHORD_QUALITY.md)完成，聽感待評估 |
| M07 | 依和弦及節奏產生旋律 | [旋律 API](M07_MELODY_CONTRACT.md)、[和弦對齊](M07_LIVE_MELODIES.md)及[瀏覽器實測](M07_BROWSER_ACCEPTANCE.md)通過，[調性比較](M07_MELODY_KEY_STUDY.md)、[並列](M07_TONE_ALIASES.md)與[替換實驗](M07_TONE_REPLACEMENT.md)完成，正式提示維持 1.2.0 |
| M08 | 驗證音樂規則，定位錯誤小節與音符 | [V01–V12 離線驗收](M08_ACCEPTANCE.md)全部通過 |
| M09 | 將有效模型轉為 ABC Notation | [整曲輸出與 A01–A12 離線驗收](M09_ACCEPTANCE.md)完成 |
| M10 | 以 ABCJS 顯示及播放樂譜 | [響應式排譜與 B06](M10_ABCJS_CONTRACT.md) 完成，M10-05 本機旋律播放完成，M10-06 B07–B11 待核准 |
| M11 | 編輯、儲存、版本管理及 MIDI 匯出 | 待規劃 |
| M12 | 準備展示與部署驗證，部署前另取授權 | 待規劃 |
