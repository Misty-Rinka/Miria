# Miria

開源的 Android 原生個人 AI 助理（Kotlin + Jetpack Compose）。

An open-source native Android personal AI assistant built with Kotlin and Jetpack Compose.

## 特色 / Highlights

- **Android 原生介面（支援 Android 10+ / `minSdk 29`）**：Kotlin + Jetpack Compose，支援全螢幕沉浸狀態欄、渲染模糊（Android 12+ 使用 `RenderEffect`，Android 10–11 自動降級為半透明羽化漸層遮罩）、柔和羽化質感與軟鍵盤 `WindowInsets.ime` 聯動。
- **首次啟動隱私權同意流程與角色商店免責聲明（v0.13.0）**：
  - **首次啟動／版本更新隱私權同意**：啟動後於引導頁之前顯示節制的全螢幕隱私權同意頁（重點摘要、可捲動完整條文、GitHub 線上版 [`PRIVACY.md`](./PRIVACY.md) 連結、「同意並繼續」／「不同意」），於 DataStore 紀錄同意版本與時間戳記；既有使用者升級後也會看到一次，未來政策版本號調升時會再次詢問。並可隨時於「設定 → 隱私與權限 → 隱私權政策」檢視或撤回同意（附本機資料刪除步驟說明）。*（註：`PRIVACY.md` 為依原始碼實際行為撰寫之開源隱私聲明，尚未經執業律師審閱 / Note: `PRIVACY.md` reflects the actual code behavior and has not been formally reviewed by a lawyer.）*
  - **角色商店免責聲明閘道與原創初始角色**：首次進入角色商店須勾選並同意免責聲明（明載僅供個人學習使用、禁止商業散佈、上傳者對原創著作權負完全責任、Miria 僅為工具載體、社群投稿不代表官方背書、檢舉下架流程）；商店儲存庫 [`Misty-Rinka/miria-characters`](https://github.com/Misty-Rinka/miria-characters) 同步新增 `DISCLAIMER.md`、GitHub 檢舉表單、預設推薦 `CC-BY-NC-4.0` 授權，並上架 3 款原創初始角色：**海月 Umi**、**書庫梟 Fuku** 與 **赤狐 Ren**。
- **省 Token 模式（v0.12.0）**：
  - **設定與首頁快速切換**：於「設定 → AI 能力來源」與首頁「+」抽屜均提供「省 Token 模式」開關（預設關閉），並支援逐對話獨立覆寫。
  - **最近 N 輪原文 + 增量浮水印滾動摘要**：開啟後僅原文傳送最近 N 輪對話（預設 6 輪，可調 2–12 輪），較早對話以逐對話快取的滾動摘要取代；摘要帶有訊息 ID 浮水印（`lastSummarizedMessageId`），僅增量併入新溢出的回合，並於回覆後在背景非阻塞更新，不拖慢下一次傳送；結構化保留事實、決定、名稱、數字、待確認問題與使用者偏好。
  - **可選「摘要使用的模型」與精簡上下文**：可自既有 AI 能力來源指定較低成本模型執行背景摘要（預設跟隨目前對話模型，離線自動退回規則抽取式摘要）；開啟時同步截斷歷史中過長的工具輸出與網頁／螢幕快照、降低 `recall_memory` 召回數量（top-k），並切換精簡版系統提示詞（完整保留 Prompt Injection 防護與角色人設）。
  - **「查看目前摘要」與「用量」節省統計**：對話頁右上角顯示低調的「省 Token」指示膠囊，點擊（或從「+」抽屜進入）可檢視、手動編修或清除目前對話摘要；「用量」頁分開顯示「累計／今日估計節省 Token」與「摘要整理消耗」，並由 Room v6 → v7 遷移完整保留既有紀錄。
- **社群角色商店與自製角色包（v0.11.0）**：
  - **免伺服器 GitHub PR 角色商店（[`Misty-Rinka/miria-characters`](https://github.com/Misty-Rinka/miria-characters)）**：所有角色包為純資料包（`manifest.json` + 圖層 PNG／WebP 與可選 Rive `.riv`，禁止任何程式碼），由 GitHub Actions 自動驗證授權、尺寸上限與 SHA-256 校驗碼並產生 `index.json`。
  - **App 內商店（側邊欄 + 設定）**：支援瀏覽、搜尋、標籤篩選、檢視作者與授權、從 `raw.githubusercontent.com`（自動備援 jsDelivr）快取下載並驗證 SHA-256 與 5 MB 上限、套用／移除與一鍵重設為預設 Miria。
  - **安全人設合併與自製角色器**：已套用角色的人設片段會安全附加於系統提示詞之後，**絕不覆蓋** Miria 的安全與防 Prompt Injection 保護；內建「自製角色」工具可匯出標準角色包 ZIP、立即本機套用，並一鍵開啟 GitHub PR 投稿指南。
- **語意記憶系統升級（v0.10.0）**：
  - **本機多語系語意向量 + FTS4 混合召回**：`recall_memory` 與對話召回全面採用混合排序（本機多語系語意向量搭配既有 FTS4 關鍵字、重要度與釘選權重，亦支援可選雲端供應商語意向量與隨需下載 ONNX 模型擴充介面）；背景 `WorkManager` 任務（`MemoryEmbeddingBackfillWorker`）自動替既有記憶補齊向量。
  - **結構化分類、自動去重與低重要度衰減**：支援「事實／偏好／人物／日期與事件」分類，記錄重要度與最後使用時間；自動偵測並合併高度相似記憶，對長期未使用且低重要度的項目逐步衰減（已釘選項目永不衰減）。
  - **「Miria 記住了什麼」記憶管理頁（側邊欄 + 設定）**：提供分類篩選、即時搜尋、來源對話跳轉、詳細檢視與編輯、釘選、單筆與批次刪除（批次刪除前跳出確認對話框），以及 JSON 匯出／匯入。
  - **對話內「已記住」微晶片與 Room v5 → v6 遷移**：當 `remember_fact` 執行時於對話顯示低調的「已記住」晶片，可一鍵編輯或復原；Room `MIGRATION_5_6` 完整保留所有既有資料並附自動化遷移測試。
- **語音輸入、朗讀與語音對話模式（v0.9.0）**：
  - **語音輸入（STT）**：對話輸入列支援麥克風錄音（搭配節制波形動態、即時部分轉錄預覽與滑動取消），引擎支援 Android `SpeechRecognizer`（Android 12+ 自動使用 `createOnDeviceSpeechRecognizer` 本機辨識，Android 10–11 安全降級）與 OpenAI 相容雲端 `/audio/transcriptions`（Whisper 風格），並於「權限管理」管理 `RECORD_AUDIO` 執行期權限。
  - **語音輸出（TTS）**：預設使用 Android `TextToSpeech`（可調語速與語言），亦支援雲端 `/audio/speech` 音色選擇；提供「自動朗讀回覆」開關、單則訊息點擊朗讀，以及新輸入時立即停止朗讀。
  - **語音對話模式（Voice Mode）**：以角色頭像為中心的通話風格畫面，頭像律動隨語音振幅即時反應；支援隨時插話打斷（Barge-in）與結束通話，並共用完整代理迴圈與安全確認卡片。
  - **設定 → 語音與用量追蹤**：可切換 STT／TTS 引擎、語言、音色、語速、自動朗讀與「僅在本機處理語音」隱私開關（開啟時強制停用雲端 STT／TTS）；雲端語音請求用量自動計入「用量」統計。
- **MCP 用戶端整合（v0.8.0，`:core:mcp`）**：
  - **Streamable HTTP 與舊版 SSE 備援**：實作完整 JSON-RPC 2.0（`initialize`、`tools/list` 分頁、`tools/call`、`resources/list` + `resources/read`、`prompts/list`），支援 `Mcp-Session-Id`、`notifications/tools/list_changed`、逾時與協程取消。
  - **驗證與加密儲存**：支援無驗證、Bearer Token、自訂靜態標頭（憑證以 Android Keystore `SecureKeyVault` 加密儲存，絕不寫入明文 DataStore）及 OAuth 2.1 PKCE（`S256` + 動態註冊 `/register` + `miria://oauth/mcp` 回呼）。
  - **設定 → MCP 伺服器**：新增／刪除伺服器、貼上 `mcpServers` JSON 快速匯入、一鍵連線測試與工具探索、逐工具啟用開關、以及逐伺服器確認策略（預設「非唯讀／破壞性工具詢問」，或「每次呼叫皆詢問」）。
  - **安全代理整合**：已啟用的 MCP 工具會以命名空間（`mcp__<server>__<tool>`）併入對話工具列表；回傳內容以 `<untrusted_mcp_data>` 包裹防範 Prompt Injection；非唯讀／破壞性呼叫跳出對話內確認卡片；對話內顯示可展開輸入／輸出的工具呼叫晶片並寫入共用活動紀錄。
- **跨 App 操作與 Intent 整合（v0.7.0）**：
  - **選用 `AccessibilityService`（`MiriaAccessibilityService`）與顯著揭露頁面**：於「設定 → 權限管理」與「設定 → 操作 App」提供完整顯著揭露與使用者同意流程，確認後方引導至系統無障礙設定。
  - **嚴格白名單與不可存取保護**：逐 App 白名單預設全不勾選；銀行、電子錢包、驗證器與密碼管理器永遠封鎖；絕不讀取或輸入密碼欄位（`isPassword`），也絕不擷取 `FLAG_SECURE` 保護視窗。
  - **優先使用系統 Intent 與 8 項代理工具**：提供 `list_apps`、`launch_app`（優先觸發撥號畫面、地圖搜尋、分享文字、`AlarmClock` 鬧鐘／計時器等標準 Intent）、`read_screen`（壓縮編號元素樹並以 `<untrusted_screen_data>` 防範 Prompt Injection）、`tap`、`type_in_app`、`scroll_app`、`global_action`（back／home／recents／notifications）與 `stop_app_control`；附單次任務步數上限與逾時保護，並與瀏覽器共用活動紀錄。
  - **安全確認與即時停止懸浮列**：傳送訊息、發文、付款購買、刪除、變更設定或撥打電話前皆跳出對話內確認卡片；操作期間顯示 `TYPE_ACCESSIBILITY_OVERLAY` 懸浮狀態條（角色頭像＋狀態），點擊即可立即停止。
  - **Google Play 政策與 `full` / `play` 建置變體**：Google Play 嚴格限制非協助身心障礙用途的 `AccessibilityService` 上架，因此專案提供兩個 Product Flavors：
    - `full`（GitHub Release 預設 APK，`./gradlew :app:assembleFullDebug`）：完整包含 `MiriaAccessibilityService` 與 `MiriaNotificationListener`。
    - `play`（Google Play 友善版本，`./gradlew :app:assemblePlayDebug`）：自 Manifest 與建置中完全排除 `MiriaAccessibilityService`，保留 `MiriaNotificationListener` 與標準 Intent 功能。
- **代理瀏覽器控制（v0.6.0）**：
  - **Iris 風格 3D 瀏覽器卡片**：僅在 Miria 實際操作瀏覽器時浮現（約 480–500 ms `cubic-bezier(.22,.72,.2,1)` 連續變形展開），並於角色頭像下方顯示即時狀態（「正在打開…」「正在閱讀…」）；支援點按展開全寬、手動接管（Take over）、查看本對話操作紀錄（Activity Log）與隨時停止。
  - **應用內 WebView 代理引擎與工具**：提供 `open_url`、`web_search`、`read_page`（注入 JS 擷取可讀文字與編號互動元素快照）、`click`、`type`、`scroll`、`back`、`screenshot`（視覺模型可選）、`close_browser`，並具備單次任務步數上限與逾時保護。
  - **安全防護與隱私隔離**：在送出表單、登入、付款購買、傳送訊息／發文或下載前自動彈出對話內確認卡片；**絕不自動填入密碼**（偵測密碼欄位或登入按鈕時直接交由使用者手動接管）；系統提示詞與 `<untrusted_page_data>` 邊界明確將網頁內容視為不可信資料以防範 Prompt Injection；使用獨立 Cookie 與快取工作階段（停用第三方 Cookie），並於「設定 → 瀏覽器」提供啟用開關、預設搜尋引擎、確認嚴格度與一鍵清除瀏覽資料。
- **本機通知讀取與摘要（v0.5.0）**：
  - 選用 `NotificationListenerService`（預設關閉，需於「設定 → 權限管理」或「設定 → 通知讀取」手動跳轉系統通知存取權啟用），所有過濾、遮蔽與儲存皆留在裝置本機。
  - **逐 App 白名單（預設全不勾選）**：分類提供訊息／電子郵件／物流與外送等建議項目，銀行與驗證器類 App 預設排除；絕不儲存 OTP／驗證碼，並自動遮蔽卡號、CVV 與敏感代碼；自動忽略 Miria 自身通知與進行中／媒體通知。
  - **本機保存與清理**：Room v4 → v5 遷移保留所有既有資料，支援 1／3／7 天自動保留期限與一鍵全部清除。
  - **對話整理與待辦建議**：提供 `list_recent_notifications` 與 `summarize_notifications` 工具（「幫我整理今天的通知」），偵測到包裹取貨、截止日或預約時，僅透過對話內確認卡片建議加入待辦（絕不自動建立）；另支援 `NOTIFICATION_DIGEST` 主動推送類型（預設關閉）及晨間簡報／晚間小結「錯過的重點」。
- **行事曆與待辦提醒（v0.4.0）**：系統行事曆讀取（`READ_CALENDAR`）與對話內確認卡片寫入（`WRITE_CALENDAR`）、本機 Room 待辦清單、使用者自建提醒（可選 `SCHEDULE_EXACT_ALARM` 準時提醒）、首頁 At a Glance 整合與對話式主動推送設定控制。
- **主動推送系統（v0.3.0）**：晨間簡報（天氣、Open-Meteo AQI 與紫外線 UV、當日記憶）、天氣與空氣品質警示、記憶後續追蹤、生日紀念日、每日一問、晚間小結、久未互動問候；由使用者模型撰寫並支援自動模板退回，`MessagingStyle` 通知支援通知列直接回覆、稍後提醒、少推這類與知道了。
- **Xiaomi MiSans 字體與字重調節**：建置時由 Gradle 自動下載並校驗官方原始 MiSans 靜態字體，支援 5 檔字重與跟隨系統字重（Android 12+）。
- **多語系支援**：繁體中文、簡體中文、English、한국어。

## Google Play 政策說明 / Google Play Policy Note (`NotificationListenerService`)

`BIND_NOTIFICATION_LISTENER_SERVICE` 屬於 Google Play 嚴格審查的高敏權限（User Data / Notification Listener policy）。若未來上架 Google Play，須注意以下事項：

- **僅為選用核心輔助功能**：通知讀取在 Miria 中預設關閉、白名單預設為空，必須由使用者於系統「通知存取權」主動授權，並清楚揭露讀取範圍與本機處理方式。
- **最小資料收集與敏感資訊排除**：絕不儲存 OTP／驗證碼或銀行驗證通知，自動遮蔽卡號與敏感代碼，並提供 1／3／7 天保留期與一鍵刪除。
- **Play Console 宣告**：若以 Play 商店版本發佈，需在 Play Console「Data safety」表單與權限宣告中如實說明通知內容僅於裝置本機處理、僅在使用者主動呼叫遠端 LLM 整理摘要時才會將該次摘要送至使用者自行設定的 LLM 供應商；若無需上架 Play，透過 GitHub Releases / F-Droid 側載發佈不受 Play 商店權限審查限制。

## 建置與測試 / Build & Tests

```bash
# 建置 Debug APK（preBuild 會自動下載並校驗官方 MiSans 字體）
./gradlew assembleDebug

# 執行單元測試
./gradlew testDebugUnitTest :core:agent:test

# 驗證 JVM 截圖快照（Paparazzi，不需模擬器）
./gradlew :app:verifyPaparazziDebug
```

## 字體授權聲明 / Font Attribution

- **Fonts: MiSans © Xiaomi** — 本專案使用小米官方發佈之 MiSans 字體，遵循 [MiSans 字體知識產權許可協議](third_party/MiSans/MiSans-License-Agreement.pdf)（免費商用、不修改原始字檔、不單獨分發字體檔案）。

## 授權 / License

GNU General Public License v3.0 — Copyright 2027 James Luo (Misty-Rinka).

部分模型列表解析與端點處理改編自 [Mangi-11/Eta](https://github.com/Mangi-11/Eta)（GPL-3.0，Copyright © 2026 蛮吉 (Mangi-11)）。


## Changelog

### v0.15.0 (2027-01-02)
- **Free FCM Cloud Wake-Up (Both Flavors + GMS-Absent Fallback)**: Integrated Firebase Cloud Messaging in both `full` and `play` flavors with automatic Google Play Services detection and graceful fallback to local `WorkManager` / `AlarmManager` on de-Googled devices or builds without `app/google-services.json`.
- **Hourly UTC Topic Wake-Up via GitHub Actions**: Subscribes only to coarse UTC hourly topics (`wake_h00`–`wake_h23`) computed from the user's local proactive schedule and timezone. A free GitHub Actions cron (`.github/workflows/fcm-wakeup.yml`) sends high-priority, data-only FCM HTTP v1 wake-up pings; all message content is still generated on-device respecting quiet hours and daily caps. See [docs/FCM_SETUP.md](docs/FCM_SETUP.md) for the free Spark-plan setup guide.
- **Privacy Policy v2**: Updated `PRIVACY.md` and in-app policy across all 4 locales to document optional FCM token/topic subscription with Google and bumped policy version to `v2`.
- **Roadmap Note**: Backend-generated cloud personalization (Firebase Cloud Functions / Blaze plan) is deferred to keep Miria 100% free to self-host and operate.

### v0.14.0 (2027-01-02)
- **Character Store Bug Fixes & Unified Character Hub**: Fixed preview image loading (async OkHttp fetch + disk cache + `raw.githubusercontent.com` / jsDelivr fallback + `BitmapFactory` rendering) and pack downloads (added `CC-BY-NC-4.0` and `CC-BY-NC-SA-4.0` to `CharacterManifestValidator.ALLOWED_LICENSES`, added download progress and inline error reporting). Merged the Character Store into the unified **Characters** page (`目前角色` / `商店` / `自製與上傳`) while keeping the Character Store disclaimer gate.
- **In-App GitHub Upload (OAuth Device Flow)**: Bind your own GitHub account via OAuth Device Flow (`public_repo` scope only, encrypted in Android Keystore via `SecureKeyVault`, no client secret in app), validate packs locally, fork `Misty-Rinka/miria-characters`, create a branch, commit `characters/<id>/` files, and open a Pull Request with confirmations.
- **Eta-Style Settings & Drawer Cleanup**: Reorganized and restyled Settings directly following [Mangi-11/Eta](https://github.com/Mangi-11/Eta) (GPL-3.0, attributed in `NOTICE` and modified files), moved **Usage** into Settings, and removed the Drawer's bottom **Logout** item and dead sign-out code.
- **Android 17 Crash Hardening & Local Diagnostics**: Removed main-thread `runBlocking` DataStore reads on startup, moved `enableEdgeToEdge` after `super.onCreate`, guarded deprecated API 35+ status/navigation contrast flags, enabled `android:enableOnBackInvokedCallback="true"`, verified 16 KB ELF alignment (`0x4000`) on all bundled `.so` libraries, and added a local-only uncaught exception recorder viewable/shareable from **Settings → About & Diagnostics** (never auto-uploaded).

