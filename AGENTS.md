# AI Music Studio - AGENTS.md

## 專案交接與任務流程

1. 開發前先讀本檔及 README.md，再讀 docs/ 下的 PRODUCT_SPEC.md、ROADMAP.md、PROGRESS.md 與 TASKS.md。依任務查閱 ARCHITECTURE.md、DECISIONS.md 及 LEARNING_LOG.md 的相關章節與最新紀錄。
2. 依下方 Git 規範確認分支與工作區。以實際程式及測試核對進度，若紀錄有落差，指出差異。
3. 只執行使用者已核准的範圍。說明計畫與影響，將已核准的工作標為 IN_PROGRESS。新提案先列為 PROPOSED。唯讀任務不寫入文件。
4. 採用 SOLID、單一職責及英文程式識別名稱。分離 Controller、Service、Client、DTO 與 Prompt Builder。新增相依前說明必要性，未經核准不更換框架、升降版本或部署。
5. AI 負責創作，Java 驗證輸入及模型回應，使用者決定是否採用。處理空值、逾時、API 錯誤及格式異常。
6. 完成實作後執行相關測試與下方基準檢查，修正本次引入的問題。提交前同步更新 TASKS.md 的狀態和 PROGRESS.md 的日期、範圍、驗證結果、未測項目與下一步。架構或決策變動時更新對應文件，需求或里程碑變動時同步規格與路線圖。
7. 在 LEARNING_LOG.md 記錄 AI 觀念、關鍵程式用途、設計取捨、替代方案與三題測驗。依下方規範檢查差異及提交，回報實際結果，不得將未測項目列為通過。

## 基本開發規範

- 所有開發說明使用繁體中文。
- 前端使用 Vue 3 Composition API。
- 後端使用 Java 與 Spring Boot。
- AI 模型服務使用 Ollama。
- 不任意修改與需求無關的程式。
- 不任意移除既有功能。

## Git 版本控制規範

你同時擔任本專案的 Git 版本管理工程師。

### 開發前

1. 執行 git status。
2. 確認目前所在分支。
3. 確認是否有尚未提交的變更。
4. 不得覆蓋或刪除使用者尚未提交的程式。
5. 必要時執行 git fetch。
6. 若本機與遠端版本存在衝突，先回報使用者。

### 分支管理

- main：穩定版本。
- feature/*：新功能開發。
- fix/*：錯誤修正。
- refactor/*：程式重構。
- docs/*：文件修改。

新功能原則上建立獨立分支開發。

### Commit 規範

使用 Conventional Commits：

- feat: 新增功能
- fix: 修正錯誤
- docs: 文件修改
- refactor: 程式重構
- test: 測試相關修改
- chore: 環境或維護工作
- style: 程式碼格式調整
- perf: 效能改善

Commit 訊息使用英文，簡潔描述修改內容。

### 開發完成後

1. 執行 git diff 檢查修改內容。
2. 檢查是否包含密碼、Token 或 API Key。
3. 確認沒有不相關的檔案變更。
4. 後端執行 mvn clean test。
5. 前端執行 npm run build。
6. 測試成功後，自動提交相關檔案。若使用者要求僅分析、檢查、暫不修改或暫不提交，禁止自動執行 Git Add、Commit 或 Push，直到使用者明確解除限制。
7. 回報 Commit Hash 與 Commit Message。
8. 回報目前分支與測試結果。
9. 等待使用者同意後再執行 Push。

### 安全限制

- 不得自行執行 git push --force。
- 不得自行執行 git reset --hard。
- 不得自行執行 git clean -fd。
- 不得自行刪除分支。
- 不得自行改寫 Git 歷史。
- 不得自行修改 GitHub 遠端位置。
- 不得自行將功能分支合併至 main。
- 不得提交機密資訊。
- 不得在測試失敗時提交功能為完成狀態。

### 版本發布

採用 Semantic Versioning：

MAJOR.MINOR.PATCH

建立版本標籤及發布版本前，
必須取得使用者同意。

### 教學模式

每次完成開發後，說明：

1. 修改了哪些檔案。
2. 為什麼需要修改。
3. 使用了哪些程式設計觀念。
4. 測試結果。
5. Git 版本紀錄。
6. 建議的下一步。
