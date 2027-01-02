# Miria Privacy Policy / 隱私權政策 / 隐私政策 / 개인정보 처리방침

**Policy Version / 政策版本：** v1 (Effective 2027-01-02)  
**Repository / 儲存庫：** https://github.com/Misty-Rinka/Miria

---

## 繁體中文（zh-TW）

Miria 是一款開源、以裝置本機為優先（local-first）的 Android 個人 AI 助理。本政策說明 Miria 實際如何處理您的資料。

### 1. 本機儲存的資料
以下資料僅儲存在您的裝置本機（Room SQLite 資料庫與 Android DataStore）：
- 對話紀錄、訊息與逐對話滾動摘要（省 Token 模式）
- 長期記憶項目與本機多語系語意向量
- 待辦事項與提醒設定
- 經您明確授權後由本機擷取的通知紀錄（自動遮蔽 OTP 驗證碼、卡號與敏感代碼）
- 主動推送執行紀錄與設定
- Token 用量與節省估算統計

### 2. API 金鑰與憑證保護
您輸入的 AI 供應商 API 金鑰、MCP 伺服器憑證與 OAuth 權杖均透過 Android Keystore（`SecureKeyVault`）加密儲存於裝置本機，不會以明文儲存，也不會傳送給 Miria 開發者。

### 3. 資料傳送至您所設定的第三方端點與模型供應商（重要說明）
- **您輸入或說出的內容將傳送至您設定的端點網域**：您在使用對話或語音功能時輸入或說出的內容（連同對話歷史／滾動摘要、召回的記憶、角色人設與工具結果），會直接由裝置傳送至**每組 API 金鑰所對應的伺服器網域（即您自行設定的 Endpoint）以及該模型供應商**。
- **請自行查閱第三方平台政策**：在使用任何第三方 API 金鑰、自訂端點、MCP 伺服器或雲端語音／向量服務之前，**請務必自行查閱該平台各自的隱私權政策與服務條款**，了解其對輸入資料之保存與使用規範。
- **其他由您啟用的直接連線**：
  - **Open-Meteo 天氣與空氣品質 API**：啟用天氣或簡報功能時，傳送城市名稱或粗略位置座標。
  - **GitHub Raw / jsDelivr**：開啟角色商店時，自 `Misty-Rinka/miria-characters` 下載目錄與您選擇安裝的角色包。
  - **OpenRouter OAuth（PKCE）**：僅在您點擊 OpenRouter 登入時開啟外部授權頁以換取 API 金鑰。

### 4. 預設不向開發者傳送任何資料與診斷紀錄政策
- **預設零傳送**：Miria 沒有開發者後端伺服器，不內含廣告 SDK 或分析追蹤，**預設不會向開發者傳送任何使用者資料**。
- **目前無任何診斷紀錄上傳**：本版本目前**不存在**任何診斷日誌或遙測上傳功能。未來若因除錯分析需要引入任何診斷日誌上傳，必將採**完全選擇加入（opt-in）**、僅傳送**經去識別化（脫敏）處理**之資料，並於啟用前在 App 內明確公告說明。

### 5. 裝置權限與用途
- **網際網路（`INTERNET`）**：連線至您設定的 AI 端點、MCP 伺服器、Open-Meteo 與角色商店。
- **通知、精準鬧鐘與開機完成（`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`、`RECEIVE_BOOT_COMPLETED`）**：發送主動簡報與待辦提醒。
- **行事曆（`READ_CALENDAR`、`WRITE_CALENDAR`）**：讀取行程；寫入行程前必先顯示確認卡片。
- **麥克風（`RECORD_AUDIO`）**：用於語音輸入與語音對話模式。
- **粗略位置（`ACCESS_COARSE_LOCATION`）**：可選用於透過 Open-Meteo 取得當地天氣與空氣品質。
- **通知存取權（`BIND_NOTIFICATION_LISTENER_SERVICE`，選用）**：僅讀取您白名單勾選之 App 通知並於本機保存，自動遮蔽 OTP 與卡號。
- **無障礙服務（`BIND_ACCESSIBILITY_SERVICE`，僅 `full` 版本提供，`play` 版本完全排除）**：僅在您同意並勾選白名單 App 後操作畫面元素；永遠封鎖銀行、錢包、驗證器、密碼管理器、密碼欄位與 `FLAG_SECURE` 視窗。

### 6. 資料匯出、刪除、撤回同意與兒童隱私
您隨時可在 App 內匯出或刪除記憶與紀錄、於「設定 → 隱私與權限 → 隱私政策」撤回同意，或透過 Android 系統「應用程式資訊 → 儲存空間 → 清除資料」或解除安裝 App 徹底刪除所有本機資料。Miria 非針對未滿 13 歲（或法定數位同意年齡）之兒童設計。

### 7. 聯絡方式
GitHub Issues：https://github.com/Misty-Rinka/Miria/issues

---

## 简体中文（zh-CN）

- **本地存储与密钥加密**：对话、滚动摘要、长期记忆与本地语义向量、待办、本地捕获通知（自动脱敏 OTP/卡号）、主动推送日志与用量仅存于设备本地 Room/DataStore；API 密钥与凭据存于 Android Keystore。
- **发送至您配置的端点与模型商**：您输入或说出的内容会直接发送至**每个 API 密钥对应的服务器域名（您配置的端点）及该模型供应商**。在使用任何第三方 API 密钥或端点前，**请务必自行查阅该平台自身的隐私政策与服务条款**。
- **默认不向开发者发送任何数据**：本应用无开发者后端、无广告、无分析追踪，**当前没有任何诊断日志上传功能**；未来若引入诊断日志分析，将仅在用户主动选择加入（opt-in）时发送**脱敏（去标识化）数据**，并在启用前于应用内明确公告。
- **其他直连与权限**：仅在您启用时直连 MCP 服务器、可选云端 STT/TTS/向量、Open-Meteo、GitHub/jsDelivr 角色商店及 OpenRouter OAuth；权限均按需申请且无障碍服务仅包含于 `full` 变体（`play` 变体已排除）。
- **导出、删除、撤回同意与儿童**：支持应用内导出/删除与撤回同意，或通过清除应用存储/卸载彻底删除；不面向 13 岁以下儿童。联系方式：https://github.com/Misty-Rinka/Miria/issues

---

## English（en）

Miria is an open-source, local-first personal AI assistant for Android.

- **On-device storage & Keystore**: Conversations, rolling summaries, long-term memories (and local embeddings), to-dos, locally captured notifications (with OTP/card redaction), proactive logs, and token usage are stored locally on your device in Room SQLite and DataStore. API keys and MCP/OAuth credentials are encrypted via Android Keystore (`SecureKeyVault`).
- **Sent to your configured API endpoint & model provider**: What you type or say (along with selected conversation history/summaries, recalled memories, persona, and tool outputs) is sent directly to the **server domain associated with each API key (the endpoint you configured) and to that model provider**. Before using any third-party API key, custom endpoint, MCP server, or cloud voice/embedding service, **you should review that platform's own privacy policy and terms yourself**.
- **No data sent to the developer by default; diagnostic logging**: Miria operates no developer backend, has no ads or analytics, and **sends no data to the developer by default**. Currently there is **no diagnostic log upload** in the app. If any diagnostic log upload is ever added in a future version, it will be **opt-in only, strictly de-identified (desensitized)**, and announced in-app before enabling.
- **Other direct connections**: Only when you use them — Open-Meteo (city or coarse location for weather/AQI), GitHub Raw / jsDelivr (Character Store packs from `Misty-Rinka/miria-characters`), and OpenRouter OAuth (PKCE).
- **Permissions**: `INTERNET`, `POST_NOTIFICATIONS`/`SCHEDULE_EXACT_ALARM`/`RECEIVE_BOOT_COMPLETED`, `READ_CALENDAR`/`WRITE_CALENDAR` (with confirmation), `RECORD_AUDIO`, `ACCESS_COARSE_LOCATION`, optional `BIND_NOTIFICATION_LISTENER_SERVICE` (local whitelisted + redacted), and optional `BIND_ACCESSIBILITY_SERVICE` (`full` build only; excluded from `play` build; banking/wallet/authenticator/password apps and password/`FLAG_SECURE` fields always blocked).
- **Export, deletion, withdrawal & children**: Export/delete in-app, withdraw consent in Settings → Privacy & Permissions → Privacy Policy, or clear Android app storage / uninstall to erase all local data. Not directed at children under 13 (or applicable age of digital consent). Contact: https://github.com/Misty-Rinka/Miria/issues

---

## 한국어（ko）

- **기기 내 저장 및 Keystore 암호화**: 대화, 누적 요약, 장기 기억 및 로컬 임베딩, 할 일, 로컬 수집 알림(OTP/카드 마스킹), 선제 알림 로그, 사용량 통계는 기기 내 Room/DataStore에만 저장되며, API 키와 자격 증명은 Android Keystore로 암호화됩니다.
- **설정한 엔드포인트 및 모델 공급자로 전송**: 사용자가 입력하거나 말한 내용은 **각 API 키에 연결된 서버 도메인(사용자가 설정한 엔드포인트)과 해당 모델 공급자**로 직접 전송됩니다. 제3자 API 키나 엔드포인트를 사용하기 전에 **해당 플랫폼의 개인정보 처리방침 및 약관을 직접 확인**하시기 바랍니다.
- **개발자 전송 없음 및 진단 로그 정책**: Miria는 광고·분석·개발자 서버가 없으며 **기본적으로 개발자에게 어떠한 데이터도 전송하지 않습니다**. 현재 버전에는 **진단 로그 업로드 기능이 없습니다**. 향후 진단 로그 분석이 도입되더라도 반드시 **사용자 선택(opt-in) 기반의 비식별화(탈민감화) 데이터만** 전송하며 활성화 전 앱 내에서 사전 안내합니다.
- **권한·내보내기·삭제·아동**: 필요 시에만 Open-Meteo, GitHub/jsDelivr 캐릭터 스토어, OpenRouter OAuth 및 각 기기 권한을 사용합니다(`BIND_ACCESSIBILITY_SERVICE`는 `full` 빌드 전용, `play` 빌드 제외). 앱 내 삭제/동의 철회 또는 저장소 삭제로 모든 로컬 데이터를 지울 수 있으며, 만 13세 미만 아동을 대상으로 하지 않습니다. 문의: https://github.com/Misty-Rinka/Miria/issues


---

## Policy Version 2 Addendum — Optional FCM Cloud Wake-Up (Effective 2027-01-02)

- **By default, no personal data is sent to the developer.** Miria does not operate any developer-hosted user database or analytics server.
- **FCM Token & Topic Subscription with Google**: On devices with Google Play Services (and when **Cloud scheduled wake-up** is enabled in Proactive Settings), Miria registers an anonymous Firebase Cloud Messaging (FCM) device token with Google and subscribes only to coarse UTC hourly topics (`wake_h00`–`wake_h23`) corresponding to your configured brief/recap hours.
- **Data-Only Wake-Up Pings**: A free hourly GitHub Actions workflow sends high-priority, data-only wake-up pings to those UTC topics via FCM HTTP v1. When your phone receives the ping, Miria runs its **on-device** proactive engine (respecting quiet hours and daily caps) and generates any message locally using your own configured model API key.
- **What Never Leaves Your Device**: Your chat messages, memories, calendar events, to-dos, API keys, and exact notification schedules are never sent to Google FCM or to the developer.
- **Opt-Out & GMS-Absent Fallback**: You can turn off Cloud scheduled wake-up anytime in **Settings → Proactive → Cloud Wake-Up (FCM)**. On devices without Google Play Services (or builds without `google-services.json`), Miria automatically falls back to local Android `WorkManager` and `AlarmManager` scheduling.
