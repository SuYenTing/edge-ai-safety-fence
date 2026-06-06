# Edge AI Safety Fence Android App

## Build Requirements

- Android Studio with Android SDK Platform 36 / Android 16.0 installed.
- JDK 21. The project includes Gradle JVM toolchain metadata and may download the matching JDK through Foojay when Gradle is allowed to access the network.
- No separate Gradle install is required. Use the included Gradle wrapper:

```powershell
.\gradlew.bat assembleDebug
```

- Python is optional and only needed if you want to re-download the MediaPipe model with `scripts/download_model.py`.

這是一個以 Android 裝置端 AI 為核心的安全警戒區監控 App。專案使用手機或平板的即時相機畫面，透過 MediaPipe Object Detector 載入本機 `.tflite` 模型偵測人員，並在 Jetpack Compose 畫面上疊加警戒區多邊形、偵測框與狀態提示。當偵測到 `person` 進入使用者設定的警戒區並達到指定條件時，App 會播放警報音、產生事件截圖，並把入侵事件存入本機 Room 資料庫，供後續查詢。

> 目前主流程已接上 Camera 監控、警戒區編輯、AI 偵測、入侵判斷、警報、截圖與事件歷史。專案中也保留 Image / Video Simulation 相關類別與 UI placeholder，但目前主要入口 `MainScreen` 實際連到的是 Camera 監控流程。

## 專案目標

- 在 Android 裝置端完成即時人員偵測，不依賴雲端推論。
- 讓使用者直接在相機畫面上點選警戒區頂點，建立可視化安全邊界。
- 以 AI 偵測結果與警戒區重疊比例判斷是否觸發入侵事件。
- 事件觸發時產生聲音警報、保存畫面截圖與事件紀錄。
- 提供事件列表與事件明細畫面，方便回看發生時間、模式、信心分數與截圖。

## 核心功能

### 1. 即時 Camera 監控

- `CameraX` 綁定後鏡頭。
- `PreviewView` 顯示即時相機畫面。
- `ImageAnalysis` 使用 `STRATEGY_KEEP_ONLY_LATEST`，避免分析排隊造成畫面延遲。
- 每次分析 frame 時轉成 `Bitmap`，交給 MediaPipe 偵測。
- 偵測結果回傳至 Compose 狀態，供 overlay 與入侵引擎使用。

相關檔案：

- `app/src/main/java/com/example/myapplication/camera/CameraController.kt`
- `app/src/main/java/com/example/myapplication/ui/monitor/CameraPreview.kt`
- `app/src/main/java/com/example/myapplication/camera/ImageProxyBitmapConverter.kt`
- `app/src/main/java/com/example/myapplication/camera/FrameAnalyzer.kt`

### 2. 裝置端 AI 人員偵測

- 使用 `com.google.mediapipe:tasks-vision` 的 `ObjectDetector`。
- 模型放在 Android assets 內：

```text
app/src/main/assets/models/efficientdet_lite0.tflite
```

- `PersonDetector` 只允許 `person` 類別，並用信心門檻過濾結果。
- 偵測框座標會正規化成 `0f..1f`，方便在不同尺寸畫面上繪製。

主要設定：

- Model asset path：`models/efficientdet_lite0.tflite`
- Running mode：`RunningMode.IMAGE`
- Max results：`5`
- Category allowlist：`person`
- 預設 person confidence：`0.5`

相關檔案：

- `app/src/main/java/com/example/myapplication/detection/PersonDetector.kt`
- `app/src/main/java/com/example/myapplication/detection/DetectionResult.kt`

### 3. 警戒區編輯與 Overlay

- 使用者可進入警戒區編輯模式。
- 在相機畫面上點擊新增警戒區頂點。
- 最少 3 點才可儲存，多邊形最多 8 點。
- 支援返回、儲存、復原上一點、清除全部頂點。
- Overlay 同時繪製：
  - 半透明警戒區多邊形。
  - 警戒區頂點。
  - AI 偵測框。
  - 偵測信心分數標籤。
  - 偵測框底部中心點。

相關檔案：

- `app/src/main/java/com/example/myapplication/ui/monitor/MonitorScreen.kt`
- `app/src/main/java/com/example/myapplication/ui/monitor/OverlayCanvas.kt`
- `app/src/main/java/com/example/myapplication/ui/fence/FenceCanvas.kt`
- `app/src/main/java/com/example/myapplication/fence/FencePoint.kt`
- `app/src/main/java/com/example/myapplication/fence/FencePolygon.kt`

### 4. 入侵判斷邏輯

`IntrusionEngine` 是本專案的核心判斷模組。它接收目前 frame 的 detection list、目前啟用的 fence，以及現在時間，輸出入侵狀態與是否需要觸發警報。

判斷條件：

- 偵測結果必須是 `person`。
- 偵測信心分數必須大於等於 `minScore`。
- 必須存在有效警戒區，且警戒區至少 3 點。
- 人員偵測框與警戒區必須達到最小重疊比例。
- 可用「連續 frame 數」或「停留時間」判斷是否正式觸發。
- 觸發後進入 cooldown，避免短時間重複警報。

狀態機：

```text
IDLE      沒有符合條件的入侵者
PENDING   已偵測到入侵者，但尚未達到觸發時間或 frame 數
ACTIVE    達到觸發條件，本次 update 要發出警報與截圖
COOLDOWN  警報冷卻期間，暫停重複觸發
```

輸出資料：

```kotlin
data class IntrusionOutput(
    val state: IntrusionState,
    val shouldTriggerAlarm: Boolean,
    val shouldCapturePhoto: Boolean,
    val currentConfidence: Float? = null
)
```

相關檔案：

- `app/src/main/java/com/example/myapplication/detection/IntrusionEngine.kt`
- `app/src/main/java/com/example/myapplication/model/IntrusionState.kt`
- `app/src/main/java/com/example/myapplication/model/IntrusionOutput.kt`
- `app/src/test/java/com/example/myapplication/IntrusionEngineTest.kt`

### 5. 警報播放與事件截圖

- 觸發入侵時使用 `ToneGenerator` 產生警報音。
- `AlarmCooldownManager` 控制警報播放間隔。
- `PhotoCaptureManager` 將目前畫面與 overlay 合成成 JPEG。
- 截圖存放於 App-specific external storage：

```text
Android/data/<applicationId>/files/Pictures/intrusion_events/
```

檔名格式：

```text
intrusion_<mode>_<yyyyMMdd_HHmmss>.jpg
```

相關檔案：

- `app/src/main/java/com/example/myapplication/alarm/AlarmPlayer.kt`
- `app/src/main/java/com/example/myapplication/alarm/AlarmCooldownManager.kt`
- `app/src/main/java/com/example/myapplication/camera/PhotoCaptureManager.kt`

### 6. 事件歷史與事件明細

- Room 持久化儲存入侵事件。
- 事件列表依發生時間倒序排列。
- 支援刪除單一事件與清空所有事件。
- 明細頁會顯示：
  - 事件模式。
  - 事件狀態。
  - 發生時間。
  - AI 信心分數。
  - 當時保存的截圖。

相關檔案：

- `app/src/main/java/com/example/myapplication/ui/history/EventHistoryScreen.kt`
- `app/src/main/java/com/example/myapplication/ui/history/EventDetailScreen.kt`
- `app/src/main/java/com/example/myapplication/data/repository/EventRepository.kt`

## App 使用流程

```text
啟動 App
  -> MainActivity 初始化 Room、Repository、PersonDetector
  -> 顯示 Splash Screen
  -> 檢查模型是否存在於 assets
  -> 進入 Camera 監控畫面
  -> 使用者可編輯警戒區
  -> CameraX 持續提供 preview 與 ImageAnalysis frame
  -> MediaPipe 偵測 person
  -> OverlayCanvas 繪製偵測框與警戒區
  -> IntrusionEngine 判斷是否入侵
  -> 觸發警報、保存截圖、寫入 Room
  -> 使用者可在事件歷史查看紀錄
```

## 專案架構

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/
│       │   │   └── models/
│       │   │       └── efficientdet_lite0.tflite
│       │   ├── java/com/example/myapplication/
│       │   │   ├── MainActivity.kt
│       │   │   ├── alarm/
│       │   │   ├── camera/
│       │   │   ├── data/
│       │   │   ├── detection/
│       │   │   ├── fence/
│       │   │   ├── model/
│       │   │   ├── simulation/
│       │   │   ├── startup/
│       │   │   └── ui/
│       │   └── res/
│       ├── test/
│       └── androidTest/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

### Package 說明

| Package | 職責 |
| --- | --- |
| `alarm` | 警報播放、冷卻控制 |
| `camera` | CameraX 綁定、frame 分析、Bitmap 轉換、截圖保存 |
| `data.local` | Room database、DAO、Entity |
| `data.repository` | 封裝資料存取，提供 UI 使用的 domain model 與 Flow |
| `detection` | MediaPipe person detector、偵測結果模型、入侵判斷引擎 |
| `fence` | 警戒區座標、多邊形資料、point-in-polygon 工具 |
| `model` | App 狀態與設定資料模型 |
| `simulation` | 圖片與影片模擬 controller，目前保留為擴充用 |
| `startup` | App 啟動狀態模型 |
| `ui.main` | App root screen、Splash、設定、資訊頁 |
| `ui.monitor` | Camera 監控、Overlay、工具列與警報流程 |
| `ui.history` | 事件列表與事件明細 |
| `ui.fence` | 獨立警戒區 Canvas 元件 |

## 主要資料模型

### DetectionResult

```kotlin
data class DetectionResult(
    val label: String,
    val score: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)
```

座標採用 normalized coordinate，`left/top/right/bottom` 都是 `0f..1f`。這讓相同資料可用於不同解析度的相機畫面、截圖與 Compose Canvas。

### FencePolygon

```kotlin
data class FencePolygon(
    val id: Long = 0L,
    val name: String = "Default Fence",
    val points: List<FencePoint>
)
```

警戒區點位同樣採用 normalized coordinate。儲存到 Room 時會轉成 JSON 字串。

### MonitoringSettings

```kotlin
data class MonitoringSettings(
    val personConfidence: Float = 0.5f,
    val overlapThreshold: Float = 0.2f,
    val intrusionSeconds: Float = 3f,
    val cooldownSeconds: Float = 3f
)
```

可調整項目：

- `personConfidence`：AI 偵測人員的最低信心分數。
- `overlapThreshold`：偵測框與警戒區的最低重疊比例。
- `intrusionSeconds`：入侵者需要停留多久才觸發警報。
- `cooldownSeconds`：警報觸發後的冷卻時間。

### IntrusionEventEntity

```kotlin
@Entity(tableName = "intrusion_events")
data class IntrusionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val fenceId: Long?,
    val startedAt: Long,
    val endedAt: Long? = null,
    val imagePath: String,
    val confidence: Float,
    val status: String
)
```

## Room 資料庫

資料庫名稱：

```text
edge_ai_safety_fence.db
```

Entities：

- `FenceEntity`
- `IntrusionEventEntity`

DAOs：

- `FenceDao`
  - `getActiveFence()`
  - `upsertFence(fence)`
  - `deleteFence(id)`
- `IntrusionEventDao`
  - `insertEvent(event)`
  - `getAllEvents()`
  - `getEventById(id)`
  - `deleteEvent(id)`
  - `deleteAllEvents()`

Repository：

- `FenceRepository`：將 `FenceEntity.pointsJson` 與 `FencePolygon.points` 互轉。
- `EventRepository`：封裝入侵事件新增、查詢與刪除。

## 使用技術

| 類別 | 技術 | 專案用途 |
| --- | --- | --- |
| 語言 | Kotlin | Android app 主要開發語言 |
| Build | Gradle Kotlin DSL | 專案建置、依賴管理、plugin 設定 |
| Android Plugin | Android Gradle Plugin 9.2.1 | Android application module 建置 |
| UI | Jetpack Compose | 主要畫面、工具列、設定頁、事件頁、Splash Screen |
| UI 元件 | Material 3、Material Icons Extended | Button、Surface、Slider、IconButton、Dialog 等 UI 元件 |
| Camera | CameraX | 即時相機 preview 與 frame analysis |
| AI | MediaPipe Tasks Vision | 載入 TFLite object detector 並偵測 `person` |
| Model | EfficientDet-Lite0 `.tflite` | 裝置端物件偵測模型 |
| Database | Room | 本機儲存警戒區與入侵事件 |
| Async | Kotlin Coroutines、Flow | 背景偵測、資料流收集、Repository 操作 |
| Media | Android ToneGenerator | 觸發入侵時播放警報音 |
| Video 擴充 | AndroidX Media3、MediaMetadataRetriever | 專案已加入依賴與部分類別，預留影片模擬擴充 |
| 測試 | JUnit 4 | `IntrusionEngine` 與 point-in-polygon 單元測試 |

## 版本與環境

此專案目前的版本設定集中在 `gradle/libs.versions.toml`。

| 項目 | 版本 |
| --- | --- |
| Android Gradle Plugin | `9.2.1` |
| Kotlin | `2.2.10` |
| KSP | `2.2.10-2.0.2` |
| Compile SDK | `36.1` |
| Min SDK | `26` |
| Target SDK | `36` |
| Java compatibility | `Java 11` |
| Compose BOM | `2026.05.01` |
| Room | `2.8.4` |
| CameraX | `1.6.1` |
| MediaPipe Tasks Vision | `0.10.35` |
| Media3 | `1.10.1` |
| Coroutines | `1.10.2` |

## 權限

`AndroidManifest.xml` 目前使用：

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

相機權限在 Compose UI 中透過 `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` 動態請求。

## 建置與執行

### 使用 Android Studio

1. 使用 Android Studio 開啟專案根目錄。
2. 等待 Gradle sync 完成。
3. 確認 `app/src/main/assets/models/efficientdet_lite0.tflite` 存在。
4. 選擇實體 Android 裝置或模擬器。
5. 執行 `app` configuration。
6. 首次進入 Camera 畫面時授權相機權限。

### 使用命令列

Windows：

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

## 測試內容

目前單元測試集中在入侵判斷核心：

- `PointInPolygon.isPointInPolygon()` 可正確判斷點是否在多邊形內。
- `IntrusionEngine` 可依設定的連續 frame 數觸發警報。
- 非 `person` 或低信心分數 detection 不會觸發。
- 重疊比例判斷會考慮偵測框與警戒區覆蓋比例。

測試檔案：

```text
app/src/test/java/com/example/myapplication/IntrusionEngineTest.kt
```

## 目前已知限制與後續可擴充方向

- 主畫面目前實際使用 Camera 監控流程，`ImageSimulationView`、`VideoSimulationView` 與 simulation controller 尚未完全接入主導航。
- `Media3` 與 `VideoFrameExtractor` 已存在，可作為未來影片模擬模式的基礎。
- 警報音目前使用系統 `ToneGenerator`，未使用自訂音效檔。
- Room migration 尚未建立；資料庫 version 目前是 `1`，後續若調整 Entity 欄位需補 migration。
- `exportSchema = false`，若要正式維護資料庫版本，建議改為輸出 schema。
- AI 模型目前直接打包在 assets，因此 APK 體積會包含模型檔。
- 目前事件截圖存在 App-specific external storage，移除 App 時通常會一併刪除。

## 重要檔案速查

| 檔案 | 用途 |
| --- | --- |
| `MainActivity.kt` | App 入口，初始化資料庫、repository、detector、Compose root |
| `MainScreen.kt` | 管理 Camera、History、Settings、Info 等畫面切換 |
| `MonitorScreen.kt` | 監控主畫面、警戒區編輯、警報觸發、事件保存 |
| `CameraPreview.kt` | CameraX preview 與 frame detection |
| `PersonDetector.kt` | MediaPipe ObjectDetector 封裝 |
| `IntrusionEngine.kt` | 入侵判斷狀態機與重疊比例計算 |
| `OverlayCanvas.kt` | 繪製警戒區、偵測框與信心分數 |
| `AppDatabase.kt` | Room database 定義 |
| `FenceRepository.kt` | 警戒區資料轉換與保存 |
| `EventRepository.kt` | 入侵事件紀錄 |
| `EventHistoryScreen.kt` | 事件列表 |
| `EventDetailScreen.kt` | 事件明細與截圖顯示 |
| `IntrusionEngineTest.kt` | 入侵判斷單元測試 |
