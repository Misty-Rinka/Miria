# Miria

開源的 Android 原生個人 AI 助理（Kotlin + Jetpack Compose）。

An open-source native Android personal AI assistant built with Kotlin and Jetpack Compose.

## 特色 / Highlights

- **Android 原生介面（支援 Android 10+ / `minSdk 29`）**：Kotlin + Jetpack Compose，支援全螢幕沉浸狀態欄、渲染模糊（Android 12+ 使用 `RenderEffect`，Android 10–11 自動降級為半透明羽化漸層遮罩）、柔和羽化質感與軟鍵盤 `WindowInsets.ime` 聯動。
- **行事曆與待辦提醒（v0.4.0）**：
  - 透過 `CalendarContract` 讀取系統行事曆（`READ_CALENDAR` 選用）；支援對話內「行事曆草稿確認卡片」，僅在使用者點擊「加入行事曆」且授權 `WRITE_CALENDAR` 後才寫入系統行事曆（絕不靜默新增）。
  - 本機 Room 待辦清單（Room v3 → v4 遷移保留所有既有資料），可由側邊欄或設定進入「待辦事項」快速新增與勾選，亦可直接於對話中透過工具新增、查詢、完成待辦與提醒（例如「明天九點提醒我交房租」）。
  - 使用者自建提醒經由主動推送引擎送達（不受每日上限限制；若指定明確時間則可穿透勿擾時段），並提供選用「準時提醒」開關（申請 `SCHEDULE_EXACT_ALARM`，未授權自動退回非精準排程；不使用 `USE_EXACT_ALARM`）。
  - 首頁 At a Glance、晨間簡報與晚間小結整合當日真實行程與待辦；支援行事曆事件提前提醒（預設關閉，15／30／60 分鐘前）與對話式控制主動推送設定（例如「早上不要提醒我」、「一天最多一則」）。
- **主動推送系統（v0.3.0）**：晨間簡報（天氣、Open-Meteo AQI 與紫外線 UV、當日記憶）、天氣與空氣品質警示、記憶後續追蹤、生日紀念日、每日一問、晚間小結、久未互動問候；由使用者模型撰寫（含每日 token 預算與自動模板退回），`MessagingStyle` 通知支援通知列直接回覆、稍後提醒、少推這類與知道了。
- **Xiaomi MiSans 字體與字重調節**：建置時由 Gradle 自動從小米官網下載並校驗官方原始 MiSans 靜態字體（不修改字檔、不提交進 Git 倉庫）；支援 5 檔字重與跟隨系統字重（Android 12+ `Configuration.fontWeightAdjustment`）。
- **多語系支援**：繁體中文、簡體中文、English、한국어。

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
