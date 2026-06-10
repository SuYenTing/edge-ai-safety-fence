# 電子安全圍籬 Android App

## 專案說明

此專案為成功大學工資管碩專班**行動網路技術與應用**(劉任修教授授課)之期末報告，以規格驅動開發([文件連結](specs.md))加上Codex輔助寫成。

這是一個以 Android 裝置端 AI 為核心的安全警戒區監控 App。它使用手機或平板的即時相機畫面，透過 MediaPipe Object Detector 載入本機 `.tflite` 模型偵測人員，並在畫面上疊加警戒區多邊形、偵測框與狀態提示。

當 App 偵測到人員進入使用者設定的警戒區，且符合信心分數、重疊比例、連續影格或停留時間等條件時，會觸發警報、產生事件截圖，並把入侵事件存入本機 Room 資料庫，方便後續查詢。

目前主流程已包含相機監控、警戒區編輯、AI 偵測、入侵判斷、警報、截圖與事件歷史。專案中也保留圖片與影片模擬相關類別，後續可擴充為離線測試模式。

[專案簡報連結](https://docs.google.com/presentation/d/1rq6-mDHOYPo-1eyL6ZJ15oLOlSuLi3o3naRD8iBpYZA/edit?usp=sharing)

## 專案目標

- 在 Android 裝置端完成即時人員偵測，不依賴雲端推論。
- 讓使用者直接在相機畫面上點選警戒區頂點，建立可視化安全邊界。
- 以 AI 偵測結果與警戒區重疊比例判斷是否觸發入侵事件。
- 事件觸發時播放警報音、保存畫面截圖與事件紀錄。
- 提供事件列表與事件明細畫面，方便回看發生時間、模式、信心分數與截圖。

## 主要功能

### 即時相機監控

- 使用 CameraX 綁定後鏡頭。
- 使用 `PreviewView` 顯示即時相機畫面。
- 使用 `ImageAnalysis` 分析最新影格，避免分析排隊造成延遲。
- 將相機影格轉成 `Bitmap` 後交給 MediaPipe 偵測。
- 將偵測結果回傳至 Compose 狀態，用於畫面疊圖與入侵判斷。
- 辨識功能可由工具列手動開啟或關閉；App 每次開啟時預設為關閉辨識。
- 監控畫面左下角以單行顯示辨識狀態、畫面狀態與 FPS。
- 橫向手機畫面中，右側直向工具列支援上下滑動，避免資訊等按鈕因高度不足被裁切。

### 裝置端 AI 人員偵測

- 使用 `com.google.mediapipe:tasks-vision` 的 `ObjectDetector`。
- 模型放在 Android assets 內：

```text
app/src/main/assets/models/efficientdet_lite0.tflite
```

- `PersonDetector` 只允許 `person` 類別，並用信心門檻過濾結果。
- 偵測框座標會正規化為 `0f..1f`，方便在不同尺寸畫面上繪製。

主要偵測設定：

| 項目 | 設定 |
| --- | --- |
| 模型路徑 | `models/efficientdet_lite0.tflite` |
| 執行模式 | `RunningMode.IMAGE` |
| 最大結果數 | `5` |
| 類別白名單 | `person` |
| 預設信心門檻 | `0.5` |

### 警戒區編輯與畫面疊圖

- 使用者可在相機畫面上點擊新增警戒區頂點。
- 警戒區至少需要 3 個頂點才可儲存。
- 多邊形最多支援 8 個頂點。
- 支援儲存、復原上一點、清除全部頂點。
- 監控畫面會繪製警戒區、頂點、AI 偵測框、信心分數與偵測框底部中心點。
- 圍籬編輯時狀態列會顯示目前編輯點數。

### 入侵判斷

`IntrusionEngine` 是本專案的核心判斷模組。它接收目前影格的偵測結果、目前啟用的警戒區與現在時間，輸出目前入侵狀態，以及是否需要觸發警報與截圖。

判斷條件包含：

- 偵測結果必須是 `person`。
- 偵測信心分數必須大於等於設定門檻。
- 必須存在有效警戒區，且警戒區至少有 3 個頂點。
- 人員偵測框與警戒區必須達到最小重疊比例。
- 可依連續影格數或停留時間判斷是否正式觸發。
- 觸發後會進入冷卻狀態，避免短時間重複警報。

狀態機：

```text
IDLE      沒有符合條件的入侵者
PENDING   已偵測到入侵者，但尚未達到觸發條件
ACTIVE    達到觸發條件，本次更新需要警報與截圖
COOLDOWN  警報冷卻期間，暫停重複觸發
```

### 警報、截圖與事件紀錄

- 警報音使用 Android `ToneGenerator` 播放。
- 事件截圖由 `PhotoCaptureManager` 保存。
- 警戒區與入侵事件使用 Room 儲存在本機資料庫。
- 事件歷史頁可查看事件時間、監控模式、信心分數與截圖。
- 事件明細頁支援直向與橫向版面；直向時事件資訊位於上方，事件照片顯示於下方。

事件截圖預設保存於 App 專用外部儲存空間：

```text
Android/data/<applicationId>/files/Pictures/intrusion_events/
```

## 技術架構

| 類別 | 技術 | 用途 |
| --- | --- | --- |
| 開發語言 | Kotlin | Android App 主要開發語言 |
| 建置系統 | Gradle Kotlin DSL | 專案建置與依賴管理 |
| Android 建置 | Android Gradle Plugin | Android application module 建置 |
| 使用者介面 | Jetpack Compose | 主要畫面、工具列、設定頁、事件頁與啟動畫面 |
| UI 元件 | Material 3 | 按鈕、對話框、滑桿與版面元件 |
| 相機 | CameraX | 即時預覽與影格分析 |
| AI 偵測 | MediaPipe Tasks Vision | 載入 TFLite 物件偵測模型 |
| AI 模型 | EfficientDet-Lite0 | 裝置端人員偵測 |
| 資料庫 | Room | 本機儲存警戒區與入侵事件 |
| 非同步處理 | Kotlin Coroutines、Flow | 背景偵測、資料流收集與資料庫操作 |
| 影片擴充 | AndroidX Media3 | 預留影片模擬模式使用 |
| 測試 | JUnit 4 | 入侵判斷與幾何判斷單元測試 |

## 版本與環境需求

此專案目前版本設定集中在 `gradle/libs.versions.toml`。

| 項目 | 版本 |
| --- | --- |
| Android Gradle Plugin | `9.2.1` |
| Kotlin | `2.2.10` |
| KSP | `2.2.10-2.0.2` |
| Compile SDK | `36.1` |
| Min SDK | `26` |
| Target SDK | `36` |
| Java compatibility | `Java 11` |
| Gradle wrapper | `9.4.1` |
| JDK toolchain | `21` |
| Compose BOM | `2026.05.01` |
| Room | `2.8.4` |
| CameraX | `1.6.1` |
| MediaPipe Tasks Vision | `0.10.35` |
| Media3 | `1.10.1` |
| Coroutines | `1.10.2` |

建置前請確認已安裝：

- Android Studio。
- Android SDK Platform 36 / Android 16.0。
- JDK 21。專案包含 Gradle JVM toolchain 設定，允許網路時 Gradle 可透過 Foojay 下載對應 JDK。

不需要另外安裝 Gradle，請使用專案內建的 Gradle wrapper。

Python 為選用工具，只有在需要重新下載 MediaPipe 模型時才會用到 `scripts/download_model.py`。

## 建置與執行

### 使用 Android Studio

1. 使用 Android Studio 開啟專案根目錄。
2. 等待 Gradle sync 完成。
3. 確認模型檔存在於 `app/src/main/assets/models/efficientdet_lite0.tflite`。
4. 選擇實體 Android 裝置或模擬器。
5. 執行 `app` configuration。
6. 首次進入相機畫面時授權相機權限。

### 使用命令列

建置 Debug APK：

```powershell
.\gradlew.bat assembleDebug
```

執行單元測試：

```powershell
.\gradlew.bat testDebugUnitTest
```

安裝 Debug APK：

```powershell
.\gradlew.bat installDebug
```

## 權限

`AndroidManifest.xml` 目前使用相機權限：

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

相機權限會在 App 執行時透過 Android runtime permission 流程動態請求。

## 專案結構

```text
app/src/main/java/com/example/myapplication/
├── alarm/          警報播放與冷卻控制
├── camera/         CameraX 控制、影格分析、Bitmap 轉換、截圖保存
├── data/           Room DAO、Entity、Database 與 Repository
├── detection/      AI 偵測封裝與入侵判斷引擎
├── fence/          警戒區資料結構與幾何判斷
├── model/          監控狀態、模式與設定資料
├── simulation/     圖片與影片模擬模式預留邏輯
├── startup/        啟動畫面狀態
└── ui/             Compose 使用者介面
```

## 重要檔案

| 檔案 | 用途 |
| --- | --- |
| `MainActivity.kt` | App 入口，初始化資料庫、Repository、Detector 與 Compose root |
| `MainScreen.kt` | 管理監控、歷史、設定與資訊畫面切換 |
| `MonitorScreen.kt` | 監控主畫面、辨識開關、狀態列、警戒區編輯、警報觸發與事件保存 |
| `CameraPreview.kt` | CameraX preview、影格偵測、辨識啟停與 FPS 回報 |
| `PersonDetector.kt` | MediaPipe ObjectDetector 封裝 |
| `IntrusionEngine.kt` | 入侵判斷狀態機與重疊比例計算 |
| `OverlayCanvas.kt` | 繪製警戒區、偵測框與信心分數 |
| `AppDatabase.kt` | Room database 定義 |
| `FenceRepository.kt` | 警戒區資料轉換與保存 |
| `EventRepository.kt` | 入侵事件紀錄 |
| `EventHistoryScreen.kt` | 事件列表 |
| `EventDetailScreen.kt` | 事件明細與截圖顯示 |
| `IntrusionEngineTest.kt` | 入侵判斷單元測試 |

## 測試內容

目前單元測試集中在入侵判斷核心：

- `PointInPolygon.isPointInPolygon()` 可正確判斷點是否在多邊形內。
- `IntrusionEngine` 可依設定的連續影格數觸發警報。
- 非 `person` 或低信心分數偵測結果不會觸發。
- 重疊比例判斷會考慮偵測框與警戒區覆蓋比例。

測試檔案：

```text
app/src/test/java/com/example/myapplication/IntrusionEngineTest.kt
```

## 目前限制與後續方向

- 主畫面目前以相機監控流程為主，圖片與影片模擬模式尚未完整接入主導航。
- `Media3` 與 `VideoFrameExtractor` 已存在，可作為未來影片模擬模式的基礎。
- 警報音目前使用系統 `ToneGenerator`，尚未使用自訂音效檔。
- Room migration 尚未建立，資料庫版本目前是 `1`，後續若調整 Entity 欄位需補 migration。
- `exportSchema = false`，若要正式維護資料庫版本，建議改為輸出 schema。
- AI 模型目前直接打包在 assets，因此 APK 體積會包含模型檔。
- 事件截圖存在 App 專用外部儲存空間，移除 App 時通常會一併刪除。

## GitHub 上傳內容

本 repository 只追蹤建置與執行必要檔案，已排除本機設定與產物，例如：

- `local.properties`
- `.gradle/`
- `.gradle-user/`
- `.idea/`
- `app/build/`
- 根目錄截圖與本機筆記
