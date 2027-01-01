# Miria

開源的 Android 原生個人 AI 助理（Kotlin + Jetpack Compose）。

An open-source native Android personal AI assistant built with Kotlin and Jetpack Compose.

## 特色 / Highlights

- **Android 原生介面（支援 Android 10+ / `minSdk 29`）**：Kotlin + Jetpack Compose，支援全螢幕沉浸狀態欄、渲染模糊（Android 12+ 使用 `RenderEffect`，Android 10–11 自動降級為半透明羽化漸層遮罩）、柔和羽化質感與軟鍵盤 `WindowInsets.ime` 聯動。
- **主動推送系統（v0.3.0）**：
  - 晨間簡報（整合天氣、Open-Meteo 空氣品質 AQI 與紫外線 UV、以及當日相關記憶）、天氣與空氣品質／紫外線變化提醒、記憶後續追蹤、生日與紀念日前一天提醒、每日一問、晚間小結與久未互動問候。
  - 由使用者已設定的 LLM 撰寫自然簡短訊息（含每日 token 預算上限、計入用量統計，無模型／超額／失敗時自動退回多語模板）。
  - 平日／假日分開排程與勿擾時段、每日上限、最小間隔、去重、暫停推送、連續忽略自動降頻，以及 `MessagingStyle` 聊天室風格通知（含 Miria 頭像、鎖屏預設隱藏內容、通知列直接回覆／稍後提醒／少推這類／知道了）。
  - 全程僅使用非精準排程（`AlarmManager.setWindow()` + `WorkManager`），不申請精準鬧鐘或前景服務權限。
- **Xiaomi MiSans 字體與字重調節**：建置時由 Gradle 自動從小米官網下載並校驗官方原始 MiSans 靜態字體（不修改字檔、不提交進 Git 倉庫）；可在「設定 → 顯示 → 字體 / Font」即時調整 5 檔字重或跟隨系統字重（Android 12+ 支援 `Configuration.fontWeightAdjustment`），並以 DataStore 持久化。
- **多語系支援**：繁體中文、簡體中文、English、한국어。

## 建置與測試 / Build & Tests

```bash
# 建置 Debug APK（preBuild 會自動下載並校驗官方 MiSans 字體）
./gradlew assembleDebug

# 執行單元測試
./gradlew testDebugUnitTest

# 驗證 JVM 截圖快照（Paparazzi，不需模擬器）
./gradlew :app:verifyPaparazziDebug
```

## 字體授權聲明 / Font Attribution

- **Fonts: MiSans © Xiaomi** — 本專案使用小米官方發佈之 MiSans 字體，遵循 [MiSans 字體知識產權許可協議](third_party/MiSans/MiSans-License-Agreement.pdf)（免費商用、不修改原始字檔、不單獨分發字體檔案）。

## 授權 / License

GNU General Public License v3.0 — Copyright 2027 James Luo (Misty-Rinka).

部分模型列表解析與端點處理改編自 [Mangi-11/Eta](https://github.com/Mangi-11/Eta)（GPL-3.0，Copyright © 2026 蛮吉 (Mangi-11)）。
