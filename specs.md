# Android AI 電子圍籬工安監控系統開發規格書

## 1. 專案名稱

Android AI 電子圍籬工安監控系統
Android Edge AI Safety Fence App

---

## 2. 專案目的

開發一套可於 Android 手機端執行的 AI 工安監控 App，透過手機相機、測試圖片或測試影片進行人員辨識，並由使用者自行劃定電子圍籬範圍。系統需支援「進入危險區」與「離開安全範圍」兩種告警模式；當系統偵測到人員符合設定的圍籬告警條件時，需即時發出告警聲、擷取事件影像並記錄事件資料。

本系統需以 Edge AI 為核心，第一版以離線運作為主，不依賴雲端服務。

---

## 3. 目標使用情境

### 3.1 實機監控情境

使用者以 Android 手機對準現場危險區域或安全活動範圍，於畫面上劃定電子圍籬，並在設定頁選擇告警模式。系統即時辨識畫面中的人員；當告警模式為「進入危險區」時，人員進入圍籬區域會觸發警示；當告警模式為「離開安全範圍」時，人員跑出圍籬區域會觸發警示。觸發時手機需發出警示音並拍照存證。

### 3.2 模擬器測試情境

Android 模擬器無法有效取得真實工安場景影像，因此系統需支援圖片與影片模擬模式，供開發測試與展示使用。

---

## 4. 核心功能範圍

### 4.1 MVP 必要功能

* Android App 基本架構
* Camera Mode：使用手機相機即時監控
* Image Simulation Mode：使用圖片測試
* Video Simulation Mode：使用影片測試
* MediaPipe 人員偵測
* 使用者自訂電子圍籬
* 告警模式設定：進入危險區 / 離開安全範圍
* Point-in-Polygon 圍籬告警判斷
* 告警事件成立時播放告警聲
* 告警事件成立時擷取照片或影格
* Room 儲存事件紀錄
* 事件紀錄列表與事件照片查看

### 4.2 第一版暫不實作

* 多台手機同步
* 雲端上傳
* NAS 上傳
* 推播通知
* 多圍籬管理
* PPE 安全帽/背心辨識
* 跌倒偵測
* 人車距離辨識
* 背景長時間相機監控

---

## 5. 技術選型

| 類別    | 技術                           | 用途       | 技術說明                         |
| ----- | ---------------------------- | -------- | ---------------------------- |
| 開發平台  | Android Studio + Kotlin      | App 開發   | 用於開發 Android 原生 App 與整體系統邏輯  |
| UI    | Jetpack Compose              | 畫面與互動    | 建立監控畫面、圍籬編輯、事件紀錄頁            |
| 相機    | CameraX                      | 即時影像取得   | 提供相機預覽、影像分析與拍照功能             |
| AI 辨識 | MediaPipe Object Detector    | 偵測人員     | 使用 TFLite 模型偵測畫面中的 person    |
| 影片播放  | Media3 ExoPlayer             | 模擬影片播放   | Video Simulation Mode 播放測試影片 |
| 影格擷取  | MediaMetadataRetriever       | 影片抽幀     | 定期從影片取得影格進行 AI 偵測            |
| 圍籬判斷  | Point-in-Polygon             | 判斷是否符合告警條件 | 依告警模式判斷人員座標位於圍籬內或圍籬外         |
| 資料儲存  | Room                         | 記錄事件     | 儲存事件時間、照片路徑、偵測信心分數與告警模式     |
| 檔案儲存  | Android App-specific Storage | 儲存照片     | 儲存告警事件照片或影片截圖                |
| 告警    | SoundPool                    | 播放警示音    | 告警事件發生時播放短促警示聲               |
| 非同步   | Kotlin Coroutine             | 背景任務     | 執行 AI 推論、拍照、資料庫寫入，避免 UI 卡頓   |

---

## 6. 系統模式設計

系統需提供三種監控模式。

```kotlin
enum class MonitorMode {
    CAMERA,
    IMAGE_SIMULATION,
    VIDEO_SIMULATION
}
```

### 6.1 Camera Mode

用途：實機現場監控。

功能需求：

* 使用 CameraX 開啟後鏡頭
* 顯示即時相機預覽
* 對 ImageAnalysis 取得的影像執行 person detection
* 支援使用者在相機畫面上畫電子圍籬
* 告警事件成立時使用 CameraX ImageCapture 拍照

第一版限制：

* 固定後鏡頭
* 支援直式與橫式畫面
* 僅前景監控

### 6.2 Image Simulation Mode

用途：模擬器與開發展示。

功能需求：

* 使用者可選擇本機圖片
* 顯示圖片作為測試畫面
* 對圖片執行 MediaPipe person detection
* 支援在圖片上畫電子圍籬
* 若人員符合目前告警模式的圍籬條件，需觸發告警與事件紀錄
* 事件圖片可直接使用原始圖片或加上 overlay 後的截圖

### 6.3 Video Simulation Mode

用途：模擬器動態測試與展示人員觸發圍籬告警流程。

功能需求：

* 使用者可選擇本機影片
* 使用 Media3 ExoPlayer 播放影片
* 支援在影片畫面上畫電子圍籬
* 系統需定期抽取影片影格進行 person detection
* 預設每 500ms 偵測一次
* 若人員符合目前告警模式的圍籬條件，需觸發告警與事件紀錄
* 事件照片需儲存當下影片影格

---

## 7. AI 模型規格

### 7.1 模型格式

* 使用 `.tflite` 模型
* 建議採用 INT8 量化模型
* 模型需支援 MediaPipe Object Detector
* 模型需包含 TFLite Metadata

### 7.2 模型用途

第一版僅需偵測 `person`。

### 7.3 模型存放位置

模型需放置於 Android assets 目錄：

```text
app/src/main/assets/models/person_detector.tflite
```

MediaPipe 載入方式：

```kotlin
val baseOptions = BaseOptions.builder()
    .setModelAssetPath("models/person_detector.tflite")
    .build()
```

### 7.4 偵測條件

* 僅接受 `label == "person"`
* confidence threshold 預設為 `0.5f`
* 後續需可調整 threshold

---

## 8. 使用者操作流程

### 8.1 一般使用流程

```text
開啟 App
→ 選擇模式：Camera / Image / Video
→ 載入相機、圖片或影片
→ 設定電子圍籬
→ 於設定頁選擇告警模式：進入危險區 / 離開安全範圍
→ 開始監控
→ AI 偵測人員
→ 依告警模式判斷是否符合圍籬告警條件
→ 觸發告警 + 存證 + 記錄
→ 查看事件紀錄
```

### 8.2 圍籬設定流程

```text
點擊「編輯圍籬」
→ 在畫面上點擊新增頂點
→ 至少建立 3 個點
→ 可拖曳點位調整範圍
→ 點擊「儲存圍籬」
→ 回到監控模式
```

### 8.3 告警模式設定流程

```text
點擊「設定」
→ 選擇「進入危險區」或「離開安全範圍」
→ 儲存或立即套用設定
→ 回到監控模式
```

設定說明：

* 「進入危險區」：電子圍籬代表危險區，人員進入圍籬內時觸發告警。
* 「離開安全範圍」：電子圍籬代表安全活動範圍，人員離開圍籬外時觸發告警。
* 預設告警模式為「進入危險區」，避免改變既有 MVP 行為。

### 8.4 事件紀錄查看流程

```text
點擊「事件紀錄」
→ 顯示事件列表
→ 點選單一事件
→ 查看事件時間、監控模式、告警模式、照片、信心分數
```

---

## 9. UI 畫面需求

### 9.1 MainScreen

功能：

* 提供模式選擇
* 進入 Camera Mode、Image Simulation Mode、Video Simulation Mode

主要元件：

* Camera Mode 按鈕
* Image Simulation 按鈕
* Video Simulation 按鈕
* Event History 按鈕

### 9.2 MonitorScreen

功能：

* 顯示相機、圖片或影片畫面
* 顯示電子圍籬 overlay
* 顯示 person bounding box
* 顯示目前告警模式
* 顯示狀態：安全 / 疑似告警 / 告警中 / 冷卻中
* 顯示辨識開關狀態，App 每次開啟時預設關閉辨識
* 顯示 FPS
* 支援直式與橫式版面

版面需求：

* 狀態資訊固定顯示於畫面左下角。
* 狀態資訊需以單行文字呈現，欄位順序為：辨識、畫面狀態、FPS。
* 橫式畫面：主要預覽區在左側或中央，工具列固定於右側直向排列。
* 橫式右側直向工具列需可上下滑動，確保小尺寸手機橫向時所有操作按鈕皆可觸及。
* 直式畫面：主要預覽區在上方，工具列固定於底部橫向排列。
* 直式底部工具列需保留編輯圍籬、事件紀錄、設定、資訊等操作。
* 圍籬編輯模式在直式時同樣使用底部橫向工具列，包含返回、儲存、復原、清除。
* 旋轉畫面後，相機預覽、Overlay、person bounding box 與電子圍籬需維持同一座標系。

操作：

* 開啟辨識
* 關閉辨識
* 編輯圍籬
* 清除圍籬
* 查看紀錄
* 開啟設定頁

### 9.3 FenceEditorScreen

功能：

* 使用者可在畫面上點擊新增圍籬點
* 支援拖曳點位
* 支援清除重畫
* 支援儲存圍籬

限制：

* 最少 3 點
* 最多 8 點
* 第一版僅儲存單一圍籬

### 9.4 EventHistoryScreen

功能：

* 顯示事件列表
* 每筆事件顯示：時間、模式、縮圖、狀態

### 9.5 EventDetailScreen

功能：

* 顯示事件大圖
* 顯示事件時間
* 顯示偵測信心分數
* 顯示事件模式 Camera / Image / Video
* 顯示告警模式：進入危險區 / 離開安全範圍
* 支援直式與橫式版面；直式時事件資訊顯示在上方，事件照片顯示在畫面下方；橫式時事件資訊在左側，事件照片在右側。

### 9.6 SettingsScreen

功能：

* 顯示並調整 person confidence threshold
* 顯示並調整圍籬判斷門檻
* 顯示並調整告警成立時間或連續幀門檻
* 顯示並調整告警冷卻時間
* 新增告警模式切換控制

告警模式控制：

* 使用兩段式選項或下拉選單呈現。
* 選項為「進入危險區」與「離開安全範圍」。
* 切換後需立即影響 MonitorScreen 的 IntrusionEngine 判斷。
* 回到監控畫面時需能看出目前套用的告警模式。

---

## 10. 專案結構建議

```text
app/
 ├─ ui/
 │   ├─ main/
 │   │   └─ MainScreen.kt
 │   ├─ settings/
 │   │   └─ SettingsScreen.kt
 │   ├─ monitor/
 │   │   ├─ MonitorScreen.kt
 │   │   ├─ CameraPreview.kt
 │   │   ├─ ImageSimulationView.kt
 │   │   ├─ VideoSimulationView.kt
 │   │   ├─ OverlayCanvas.kt
 │   │   └─ MonitorViewModel.kt
 │   ├─ fence/
 │   │   ├─ FenceEditorScreen.kt
 │   │   ├─ FenceCanvas.kt
 │   │   └─ FenceViewModel.kt
 │   └─ history/
 │       ├─ EventHistoryScreen.kt
 │       └─ EventDetailScreen.kt
 │
 ├─ camera/
 │   ├─ CameraController.kt
 │   ├─ FrameAnalyzer.kt
 │   └─ PhotoCaptureManager.kt
 │
 ├─ simulation/
 │   ├─ ImageSimulationController.kt
 │   ├─ VideoSimulationController.kt
 │   └─ VideoFrameExtractor.kt
 │
 ├─ detection/
 │   ├─ PersonDetector.kt
 │   ├─ DetectionResult.kt
 │   ├─ DetectionMapper.kt
 │   └─ IntrusionEngine.kt
 │
 ├─ fence/
 │   ├─ FencePoint.kt
 │   ├─ FencePolygon.kt
 │   ├─ PointInPolygon.kt
 │   └─ FenceRepository.kt
 │
 ├─ alarm/
 │   ├─ AlarmPlayer.kt
 │   └─ AlarmCooldownManager.kt
 │
 ├─ data/
 │   ├─ local/
 │   │   ├─ AppDatabase.kt
 │   │   ├─ FenceEntity.kt
 │   │   ├─ IntrusionEventEntity.kt
 │   │   ├─ FenceDao.kt
 │   │   └─ IntrusionEventDao.kt
 │   └─ repository/
 │       ├─ FenceRepository.kt
 │       └─ EventRepository.kt
 │
 ├─ model/
 │   ├─ MonitorMode.kt
 │   ├─ AlertMode.kt
 │   ├─ MonitoringSettings.kt
 │   ├─ IntrusionState.kt
 │   └─ IntrusionOutput.kt
 │
 └─ MainActivity.kt
```

---

## 11. 核心資料模型

### 11.1 DetectionResult

```kotlin
data class DetectionResult(
    val label: String,
    val score: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val centerBottomX: Float get() = (left + right) / 2f
    val centerBottomY: Float get() = bottom
}
```

### 11.2 AlertMode

```kotlin
enum class AlertMode {
    DANGER_ZONE_ENTRY,
    SAFE_ZONE_EXIT
}
```

說明：

* `DANGER_ZONE_ENTRY`：電子圍籬代表危險區，人員進入圍籬內時觸發告警。
* `SAFE_ZONE_EXIT`：電子圍籬代表安全活動範圍，人員離開圍籬外時觸發告警。
* 預設值為 `DANGER_ZONE_ENTRY`。

### 11.3 MonitoringSettings

```kotlin
data class MonitoringSettings(
    val alertMode: AlertMode = AlertMode.DANGER_ZONE_ENTRY,
    val personConfidence: Float = 0.5f,
    val overlapThreshold: Float = 0.2f,
    val intrusionSeconds: Float = 3f,
    val cooldownSeconds: Float = 3f
)
```

### 11.4 FencePoint

```kotlin
data class FencePoint(
    val x: Float,
    val y: Float
)
```

### 11.5 FencePolygon

```kotlin
data class FencePolygon(
    val id: Long = 0L,
    val name: String = "預設圍籬",
    val points: List<FencePoint>
)
```

### 11.6 IntrusionState

```kotlin
enum class IntrusionState {
    IDLE,
    PENDING,
    ACTIVE,
    COOLDOWN
}
```

### 11.7 IntrusionOutput

```kotlin
data class IntrusionOutput(
    val state: IntrusionState,
    val shouldTriggerAlarm: Boolean,
    val shouldCapturePhoto: Boolean,
    val currentConfidence: Float? = null
)
```

---

## 12. 圍籬告警判斷邏輯

### 12.1 判斷規則

1. 只取 `label == "person"` 的偵測結果。
2. 信心分數需大於等於 `0.5f`。
3. 取人物 bounding box 的底部中心點。
4. 使用 Point-in-Polygon 判斷該點是否位於電子圍籬內。
5. 若 `AlertMode == DANGER_ZONE_ENTRY`，人員位於圍籬內即符合告警條件。
6. 若 `AlertMode == SAFE_ZONE_EXIT`，人員位於圍籬外即符合告警條件。
7. 需連續 3 幀或持續達設定秒數成立，才視為有效告警事件。
8. 事件觸發後進入冷卻時間，避免重複告警與重複拍照。

補充：

* 電子圍籬不足 3 點時，不得觸發任一告警模式。
* 畫面中有多個 person 時，只要任一 person 符合目前告警模式，即可進入 PENDING/ACTIVE 流程。
* 第一版使用同一個電子圍籬，不建立第二套安全範圍或危險區資料。

### 12.2 Point-in-Polygon

```kotlin
fun isPointInPolygon(x: Float, y: Float, polygon: List<FencePoint>): Boolean {
    if (polygon.size < 3) return false

    var inside = false
    var j = polygon.lastIndex

    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y

        val intersect = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi) + 0.000001f) + xi)

        if (intersect) inside = !inside
        j = i
    }

    return inside
}
```

### 12.3 IntrusionEngine 需求

```kotlin
class IntrusionEngine(
    private val requiredFrames: Int = 3,
    private val cooldownMs: Long = 3000L,
    private val minScore: Float = 0.5f,
    private val alertMode: AlertMode = AlertMode.DANGER_ZONE_ENTRY
) {
    fun update(
        detections: List<DetectionResult>,
        fence: FencePolygon?,
        now: Long
    ): IntrusionOutput {
        TODO("Implement intrusion state machine")
    }
}
```

狀態轉換：

```text
IDLE
→ PENDING：偵測到人符合目前告警模式，但尚未達連續幀或持續時間門檻
→ ACTIVE：連續 3 幀成立，觸發告警與截圖
→ COOLDOWN：事件觸發後進入冷卻
→ IDLE：冷卻結束且未偵測到告警條件
```

---

## 13. 事件處理流程

### 13.1 事件觸發條件

當 IntrusionEngine 輸出：

```kotlin
shouldTriggerAlarm == true
shouldCapturePhoto == true
```

系統需執行：

```text
播放告警聲
→ 擷取事件照片或影格
→ 寫入 Room 事件資料
→ 更新 UI 狀態
```

事件資料需一併記錄當下告警模式：

* `DANGER_ZONE_ENTRY`：人員進入危險區。
* `SAFE_ZONE_EXIT`：人員離開安全範圍。

### 13.2 不同模式的存證方式

| 模式                    | 存證方式                       |
| --------------------- | -------------------------- |
| Camera Mode           | 使用 CameraX ImageCapture 拍照 |
| Image Simulation Mode | 儲存目前圖片或畫面截圖                |
| Video Simulation Mode | 儲存目前影片影格                   |

---

## 14. Room 資料庫規格

### 14.1 FenceEntity

```kotlin
@Entity(tableName = "fences")
data class FenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pointsJson: String,
    val createdAt: Long,
    val updatedAt: Long
)
```

### 14.2 IntrusionEventEntity

```kotlin
@Entity(tableName = "intrusion_events")
data class IntrusionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val alertMode: String,
    val fenceId: Long?,
    val startedAt: Long,
    val endedAt: Long? = null,
    val imagePath: String,
    val confidence: Float,
    val status: String
)
```

### 14.3 DAO 需求

FenceDao：

* getActiveFence()
* upsertFence(fence)
* deleteFence(id)

IntrusionEventDao：

* insertEvent(event)
* getAllEvents()
* getEventById(id)
* deleteEvent(id)

---

## 15. 檔案儲存規格

### 15.1 事件圖片儲存位置

使用 app-specific external storage：

```text
context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)/intrusion_events/
```

### 15.2 檔名格式

```text
intrusion_{mode}_{yyyyMMdd_HHmmss}.jpg
```

範例：

```text
intrusion_camera_20260520_143022.jpg
intrusion_video_20260520_143150.jpg
```

---

## 16. 告警規格

### 16.1 告警音

使用 SoundPool 播放短促警示音。

### 16.2 告警條件

* 依設定頁目前的告警模式判斷
* 「進入危險區」模式：人員進入圍籬內時成立
* 「離開安全範圍」模式：人員離開圍籬外時成立
* 僅在事件首次成立時播放
* 預設冷卻時間 3 秒
* 冷卻期間不得重複播放

### 16.3 音效檔位置

```text
app/src/main/res/raw/alarm_beep.mp3
```

---

## 17. 權限需求

AndroidManifest 需包含：

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

Activity 方向需求：

* `MainActivity` 不得使用 `android:screenOrientation="landscape"` 鎖定橫式。
* App 需允許 Android 依裝置方向切換直式與橫式。
* 第一版不要求手動處理 `configChanges`，可讓 Activity 在旋轉時依 Android 預設生命週期重建。

若使用 Photo Picker 選擇圖片或影片，Android 13+ 優先使用 Photo Picker，盡量避免要求完整儲存權限。

---

## 18. Gradle 依賴需求

實際版本可由 Codex 依最新穩定版補齊。

```kotlin
// CameraX
implementation("androidx.camera:camera-core:<version>")
implementation("androidx.camera:camera-camera2:<version>")
implementation("androidx.camera:camera-lifecycle:<version>")
implementation("androidx.camera:camera-view:<version>")

// MediaPipe Tasks Vision
implementation("com.google.mediapipe:tasks-vision:<version>")

// Jetpack Compose
implementation("androidx.activity:activity-compose:<version>")
implementation("androidx.compose.ui:ui:<version>")
implementation("androidx.compose.material3:material3:<version>")

// Room
implementation("androidx.room:room-runtime:<version>")
ksp("androidx.room:room-compiler:<version>")
implementation("androidx.room:room-ktx:<version>")

// Media3 ExoPlayer
implementation("androidx.media3:media3-exoplayer:<version>")
implementation("androidx.media3:media3-ui:<version>")

// Kotlin Coroutine
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:<version>")
```

---

## 19. 開發階段規劃

### Phase 1：專案初始化

目標：建立 Android Studio Kotlin + Compose 專案。

工作：

* 建立專案
* 設定 Gradle dependencies
* 建立基本目錄結構
* 加入權限設定
* 建立 MainScreen

驗收：

* App 可啟動
* 可切換三種模式入口

### Phase 2：Camera Mode

目標：完成相機預覽與拍照。

工作：

* CameraX Preview
* ImageAnalysis
* ImageCapture
* 後鏡頭固定

驗收：

* 實機可看到相機畫面
* 可手動拍照測試

### Phase 3：Simulation Modes

目標：完成圖片與影片測試模式。

工作：

* 圖片選擇與顯示
* 影片選擇與播放
* 每 500ms 抽取影片影格

驗收：

* 模擬器可載入圖片
* 模擬器可播放影片
* 可取得當下測試影像 Bitmap

### Phase 4：MediaPipe 人員偵測

目標：完成 person detection。

工作：

* 放入 `person_detector.tflite`
* 實作 PersonDetector
* 對 Camera/Image/Video frame 執行偵測
* Overlay 顯示 bounding box

驗收：

* 可辨識人員
* 可顯示偵測框與 confidence

### Phase 5：電子圍籬編輯

目標：完成使用者畫圍籬。

工作：

* Compose Canvas 畫多邊形
* 點擊新增頂點
* 拖曳調整頂點
* 清除與儲存

驗收：

* 可建立至少 3 點多邊形
* 可儲存並重新載入

### Phase 6：圍籬告警判斷

目標：完成電子圍籬告警判斷，支援進入危險區與離開安全範圍兩種模式。

工作：

* 實作 Point-in-Polygon
* 實作 AlertMode 與 MonitoringSettings
* 設定頁加入告警模式切換
* 實作 IntrusionEngine
* IntrusionEngine 依 AlertMode 判斷圍籬內或圍籬外
* 連續 3 幀判斷
* 狀態切換 IDLE/PENDING/ACTIVE/COOLDOWN

驗收：

* 告警模式為「進入危險區」時，人員進入圍籬狀態變為 ACTIVE
* 告警模式為「進入危險區」時，人員未進入圍籬維持 IDLE
* 告警模式為「離開安全範圍」時，人員離開圍籬狀態變為 ACTIVE
* 告警模式為「離開安全範圍」時，人員仍在圍籬內維持 IDLE

### Phase 7：告警與存證

目標：完成事件觸發流程。

工作：

* SoundPool 播放告警
* Camera Mode 拍照
* Image/Video Mode 儲存當前畫面
* 寫入 Room
* Room 事件資料寫入 alertMode

驗收：

* 告警事件成立時會有聲音
* 告警事件成立時會產生事件圖片
* 告警事件成立時會寫入事件資料
* 事件資料包含告警模式

### Phase 8：事件紀錄頁

目標：完成歷史紀錄。

工作：

* EventHistoryScreen
* EventDetailScreen
* 顯示縮圖、時間、監控模式、告警模式、confidence

驗收：

* 可查看事件列表
* 可點擊查看事件照片
* 可查看事件是「進入危險區」或「離開安全範圍」觸發

### Phase 9：測試與優化

目標：提升穩定度與展示品質。

工作：

* 座標對齊修正
* 直式與橫式版面測試
* 旋轉後相機重啟與 Overlay 對齊測試
* 誤報測試
* 冷卻時間測試
* 效能測試
* UI 優化

驗收：

* 三種模式皆可正常觸發事件
* Camera Mode 可在直式與橫式使用
* 直式工具列顯示於底部且可正常操作
* 橫式工具列維持右側直向排列
* 手機橫向時右側工具列可上下滑動，資訊按鈕不可被裁切或消失
* 事件明細頁在手機直向時需於資訊下方顯示事件照片
* 不會連續狂叫或連續狂拍
* UI 不明顯卡頓

---

## 20. 驗收條件

MVP 完成需符合以下條件：

* App 可在 Android Studio 編譯成功
* 可於實機使用 Camera Mode
* 可於實機直式使用 Camera Mode
* 可於實機橫式使用 Camera Mode
* 可於模擬器使用 Image Simulation Mode
* 可於模擬器使用 Video Simulation Mode
* 可載入 MediaPipe `.tflite` 模型
* 可偵測畫面中的 person
* 可在畫面上繪製電子圍籬
* 可在設定頁切換告警模式：進入危險區 / 離開安全範圍
* 可判斷 person 是否進入危險區
* 可判斷 person 是否離開安全範圍
* 告警事件成立時可播放告警聲
* 告警事件成立時可儲存事件圖片
* 告警事件成立時可寫入 Room 事件紀錄
* 事件紀錄可顯示告警模式
* 可於事件紀錄頁查看歷史事件

---

## 21. 開發限制與注意事項

### 21.1 座標對齊

Camera Preview、MediaPipe detection result、Compose Overlay 與使用者點選座標必須統一座標系。第一版建議：

* 支援直式與橫式
* 固定後鏡頭
* Preview 與 Overlay 使用相同尺寸
* 先確認 bounding box 畫準，再接圍籬告警判斷

### 21.2 效能

* Camera Mode 不建議每幀都做高負載處理
* Video Simulation Mode 預設每 500ms 偵測一次
* AI 推論需放背景執行緒
* UI 更新需避免過於頻繁
* Camera Mode 需回報 FPS 供監控畫面狀態列顯示

### 21.3 告警防抖

需避免以下問題：

* 同一人持續符合告警條件造成連續告警
* 同一事件連續拍大量照片
* detection 短暫抖動造成誤報

### 21.4 模型相容性

MediaPipe Task API 使用的 `.tflite` 模型需具備 metadata。不可任意下載不相容的 TFLite 模型直接使用。

---

## 22. 建議 Codex 實作優先順序

請 Codex 依以下順序實作：

1. 建立 Android Studio Kotlin + Compose 專案架構
2. 建立 MainScreen 與 MonitorMode 切換
3. 完成 Image Simulation Mode
4. 完成 Point-in-Polygon 與 Fence Canvas
5. 完成 AlertMode 設定與 IntrusionEngine 單元邏輯
6. 接入 MediaPipe Object Detector
7. 完成 Video Simulation Mode
8. 完成 Camera Mode
9. 加入 SoundPool 告警
10. 加入 Room 事件紀錄
11. 加入 EventHistoryScreen

理由：先從圖片模式開始，最容易在模擬器測試，也最容易確認 AI 偵測、圍籬與告警模式判斷邏輯正確，再接影片與相機模式。

---

## 23. 模型取得與打包需求

### 23.1 目的

模型不由 App 執行時下載。請 Codex 在開發或建置階段協助下載 `.tflite` 模型，並將模型放入 Android 專案 assets 目錄，最後直接包進 APK。

此設計目的：

* App 安裝後可完全離線使用
* 不需要使用者端連網下載模型
* 降低工廠內部資安疑慮
* 減少 App 啟動時等待時間
* 確保每個 APK 使用固定版本模型

### 23.2 模型放置位置

模型需放置於：

```text
app/src/main/assets/models/person_detector.tflite
```

### 23.3 Codex 下載模型需求

請 Codex 在專案中建立模型下載腳本，例如：

```text
scripts/download_model.py
```

或：

```text
scripts/download_model.sh
```

腳本需求：

* 從指定 `MODEL_URL` 下載 `.tflite` 模型
* 自動建立 `app/src/main/assets/models/` 目錄
* 將模型儲存為 `person_detector.tflite`
* 若模型已存在，可選擇略過或覆蓋
* 下載完成後檢查檔案大小不可為 0

### 23.4 建置流程

```text
Codex 執行下載腳本
→ 模型存入 app/src/main/assets/models/person_detector.tflite
→ Android Studio / Gradle 建置 APK
→ 模型隨 APK 一起打包
→ App 執行時直接從 assets 載入模型
```

### 23.5 App 執行時模型載入方式

App 不需要網路下載模型，直接從 assets 載入：

```kotlin
val baseOptions = BaseOptions.builder()
    .setModelAssetPath("models/person_detector.tflite")
    .build()
```

### 23.6 注意事項

* App 不需要 `INTERNET` 權限，除非未來有雲端同步或 API 上傳需求。
* 模型版本需固定，建議於文件中記錄模型來源、版本與下載日期。
* 若未來需要更換模型，重新執行下載腳本並重新打包 APK 即可。
* 若模型來源為公司內部伺服器，請使用內網 URL。

---

## 24. 模型下載腳本範例

### 24.1 Python 版本：scripts/download_model.py

```python
from pathlib import Path
import urllib.request

MODEL_URL = "https://your-server.example.com/models/person_detector.tflite"
OUTPUT_DIR = Path("app/src/main/assets/models")
OUTPUT_FILE = OUTPUT_DIR / "person_detector.tflite"


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    if OUTPUT_FILE.exists() and OUTPUT_FILE.stat().st_size > 0:
        print(f"Model already exists: {OUTPUT_FILE}")
        return

    print(f"Downloading model from: {MODEL_URL}")
    urllib.request.urlretrieve(MODEL_URL, OUTPUT_FILE)

    if not OUTPUT_FILE.exists() or OUTPUT_FILE.stat().st_size == 0:
        raise RuntimeError("Model download failed or file is empty")

    print(f"Model saved to: {OUTPUT_FILE}")
    print(f"Model size: {OUTPUT_FILE.stat().st_size} bytes")


if __name__ == "__main__":
    main()
```

### 24.2 Shell 版本：scripts/download_model.sh

```bash
#!/usr/bin/env bash
set -e

MODEL_URL="https://your-server.example.com/models/person_detector.tflite"
OUTPUT_DIR="app/src/main/assets/models"
OUTPUT_FILE="$OUTPUT_DIR/person_detector.tflite"

mkdir -p "$OUTPUT_DIR"

if [ -s "$OUTPUT_FILE" ]; then
  echo "Model already exists: $OUTPUT_FILE"
  exit 0
fi

echo "Downloading model from: $MODEL_URL"
curl -L "$MODEL_URL" -o "$OUTPUT_FILE"

if [ ! -s "$OUTPUT_FILE" ]; then
  echo "Model download failed or file is empty"
  exit 1
fi

echo "Model saved to: $OUTPUT_FILE"
```

### 24.3 Gradle 建置前檢查建議

Codex 可選擇新增 Gradle task，確保模型存在後才允許打包：

```kotlin
tasks.register("checkModelFile") {
    doLast {
        val modelFile = file("src/main/assets/models/person_detector.tflite")
        if (!modelFile.exists() || modelFile.length() == 0L) {
            throw GradleException("Missing model file: ${modelFile.path}. Please run scripts/download_model.py first.")
        }
    }
}
```

### 24.4 Splash Screen 影響

因模型已包入 APK，Splash Screen 不需顯示「下載 AI 模型中」。啟動時只需顯示：

```text
系統初始化中...
檢查 AI 模型...
載入人員偵測模型...
準備完成
```

---

## 25. Splash Screen 啟動畫面需求

### 25.1 目的

為提升 App 專業感與使用者體驗，系統需加入 Splash Screen。啟動畫面需在 App 啟動時顯示，並於系統完成必要初始化後進入主畫面。

Splash Screen 主要用途：

* 顯示系統名稱與品牌識別
* 提升啟動質感
* 在背景初始化模型、資料庫與設定
* 顯示模型準備狀態，避免使用者看到空白畫面

---

### 25.2 顯示內容

Splash Screen 建議包含：

* App 名稱：AI 電子圍籬工安監控系統
* 副標：Edge AI Safety Fence
* App Logo 或簡單盾牌/圍籬圖示
* Loading indicator
* 初始化狀態文字

狀態文字範例：

```text
系統初始化中...
檢查 AI 模型...
載入人員偵測模型...
準備完成
```

---

### 25.3 啟動初始化流程

```text
App 啟動
→ 顯示 Splash Screen
→ 初始化 Room Database
→ 檢查模型是否存在
→ 從 assets 載入已打包的 AI 模型
→ 初始化 MediaPipe Object Detector
→ 初始化使用者設定
→ 進入 MainScreen
```

---

### 25.4 技術需求

* Android 12+ 使用 SplashScreen API
* 舊版 Android 以 Compose Splash Screen 畫面相容
* Splash 畫面不得永久卡住
* 若模型下載失敗，需導向錯誤畫面或主畫面顯示重試按鈕
* 模型下載與初始化需在背景執行，不可阻塞 UI thread

---

### 25.5 UI 設計建議

畫面風格：

* 深色背景或白色簡潔背景皆可
* 中央顯示 Logo
* 下方顯示系統名稱
* 底部顯示 loading 狀態文字

簡易排版：

```text
[ Logo / Shield Icon ]

AI 電子圍籬工安監控系統
Edge AI Safety Fence

系統初始化中...
[ Loading Indicator ]
```

---

### 25.6 App 啟動狀態模型

```kotlin
sealed class StartupState {
    object Initializing : StartupState()
    object CheckingModel : StartupState()
    object LoadingDetector : StartupState()
    object Ready : StartupState()
    data class Error(val message: String) : StartupState()
}
```

---

### 25.7 StartupViewModel 範例

```kotlin
class StartupViewModel(
    private val context: Context
) : ViewModel() {

    private val _startupState = MutableStateFlow<StartupState>(StartupState.Initializing)
    val startupState: StateFlow<StartupState> = _startupState

    fun initializeApp() {
        viewModelScope.launch {
            try {
                _startupState.value = StartupState.CheckingModel

                // Initialize MediaPipe detector using bundled asset model:
                // models/person_detector.tflite

                _startupState.value = StartupState.Ready
            } catch (e: Exception) {
                _startupState.value = StartupState.Error(
                    e.message ?: "系統初始化失敗"
                )
            }
        }
    }
}
```

---

### 25.8 Compose SplashScreen 範例

```kotlin
@Composable
fun AppSplashScreen(
    startupState: StartupState,
    onRetry: () -> Unit
) {
    val message = when (startupState) {
        StartupState.Initializing -> "系統初始化中..."
        StartupState.CheckingModel -> "檢查 AI 模型..."        StartupState.LoadingDetector -> "載入人員偵測模型..."
        StartupState.Ready -> "準備完成"
        is StartupState.Error -> startupState.message
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "AI 電子圍籬",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Edge AI Safety Fence",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (startupState is StartupState.Error) {
            Text(text = message)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text("重新嘗試")
            }
        } else {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = message)
        }
    }
}
```

---

### 25.9 MainActivity 啟動邏輯建議

```kotlin
@Composable
fun AppRoot(startupViewModel: StartupViewModel) {
    val startupState by startupViewModel.startupState.collectAsState()

    LaunchedEffect(Unit) {
        startupViewModel.initializeApp()
    }

    when (startupState) {
        StartupState.Ready -> MainScreen()
        else -> AppSplashScreen(
            startupState = startupState,
            onRetry = { startupViewModel.initializeApp() }
        )
    }
}
```

---

## 26. 一句話需求摘要

請開發一個 Android Kotlin App，支援相機、圖片與影片三種模式，使用 MediaPipe 偵測人員，讓使用者可在畫面上劃定電子圍籬，並可在設定頁選擇「進入危險區」或「離開安全範圍」告警模式；當人員符合目前告警模式時播放警示音、擷取事件照片並以 Room 儲存事件紀錄與告警模式；模型需由 Codex 在開發或建置階段下載並放入 `app/src/main/assets/models/person_detector.tflite`，隨 APK 一起打包，App 執行時直接從 assets 載入，不需執行時下載模型；App 啟動時需顯示專業 Splash Screen，並在初始化資料庫與 AI 偵測器準備完成後進入主畫面。
