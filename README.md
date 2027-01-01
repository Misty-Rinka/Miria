# Miria

開源的 Android 原生個人 AI 助理介面（Kotlin + Jetpack Compose）。

An open-source native Android personal AI assistant UI built with Kotlin and Jetpack Compose.

## 特色 / Highlights

- **Android 原生介面**：Kotlin + Jetpack Compose，支援 Android 12+（`minSdk 31`）渲染模糊與柔和羽化質感。
- **角色主題系統**：支援多組角色配色（Sprout、Lemon、Dawn Mist、Clear Breath、Noon Nap、Mocha），即時切換全介面色調，並以原創佔位角色槽預留未來的角色包格式。
- **完整互動原型（純 UI / 記憶體內示範狀態）**：
  - 聊天主畫面（背景漸層、角色槽、摘要狀態卡、羽化氣泡、模糊淡入訊息、底部輸入列）
  - 3D 斜浮半透明瀏覽器卡片與展開瀏覽器檢視
  - 角色聚焦模式、通話即時逐字稿畫面
  - 推動縮放式側滑選單（Side Drawer）
  - 每日一問（Question of the day）底部表單
  - 角色選擇網格與首頁摘要設定畫面

## 建置與截圖測試 / Build & Screenshot Tests

```bash
# 建置 Debug APK
./gradlew assembleDebug

# 產生 JVM 截圖快照（Paparazzi，不需模擬器）
./gradlew recordPaparazziDebug
```

## 授權 / License

Apache License 2.0 — Copyright 2027 James Luo (Misty-Rinka).
