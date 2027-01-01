# Miria

開源的 Android 原生個人 AI 助理介面（Kotlin + Jetpack Compose）。

An open-source native Android personal AI assistant UI built with Kotlin and Jetpack Compose.

## 特色 / Highlights

- **Android 原生介面**：Kotlin + Jetpack Compose，支援 Android 12+（`minSdk 31`）全螢幕沉浸狀態欄、渲染模糊、柔和羽化質感與軟鍵盤 `WindowInsets.ime` 聯動。
- **Xiaomi MiSans 字體與字重調節**：建置時由 Gradle 自動從小米官網下載並校驗官方原始 MiSans 靜態字體（不修改字檔、不提交進 Git 倉庫）；可在「側邊欄 → Display → 字體 / Font」即時調整 5 檔字重或跟隨系統字重（`Configuration.fontWeightAdjustment`），並以 DataStore 持久化。
- **完整互動原型（純 UI / 記憶體內示範狀態）**：
  - 聊天主畫面（背景漸層、無截斷角色槽、摘要狀態卡、羽化氣泡、模糊淡入訊息、底部輸入列）
  - 僅在 AI 操作瀏覽器時浮現的 3D 半透明瀏覽器卡片（含動態雙點游標，可點擊以 500 ms 單一表面連續展開／收合）
  - 左緣滑動跟手側滑選單（Side Drawer）、`+` 附件底部表單、角色聚焦模式、通話即時逐字稿、每日一問、角色選擇與首頁摘要設定

## 建置與截圖測試 / Build & Screenshot Tests

```bash
# 建置 Debug APK（preBuild 會自動下載並校驗官方 MiSans 字體）
./gradlew assembleDebug

# 產生 JVM 截圖快照（Paparazzi，不需模擬器）
./gradlew recordPaparazziDebug
```

## 字體授權聲明 / Font Attribution

- **Fonts: MiSans © Xiaomi** — 本專案使用小米官方發佈之 MiSans 字體，遵循 [MiSans 字體知識產權許可協議](third_party/MiSans/MiSans-License-Agreement.pdf)（免費商用、不修改原始字檔、不單獨分發字體檔案）。

## 授權 / License

GNU General Public License v3.0 — Copyright 2027 James Luo (Misty-Rinka).

部分模型列表解析與端點處理改編自 [Mangi-11/Eta](https://github.com/Mangi-11/Eta)（GPL-3.0，Copyright © 2026 蛮吉 (Mangi-11)）。
