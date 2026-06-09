# 🛡️ PixelMask（像素面具）— 项目概览

> 智能图片打码工具 Android Demo

## 项目结构

```
PixelMask/
├── settings.gradle.kts          # Gradle 配置
├── build.gradle.kts             # 根构建文件 (AGP 8.7.3 + Kotlin 2.0.21)
├── gradle.properties
├── gradle/wrapper/
│   └── gradle-wrapper.properties  # Gradle 8.9
└── app/
    ├── build.gradle.kts         # ML Kit + Compose 依赖
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml  # ⚠️ 无 INTERNET 权限
        ├── res/
        │   ├── values/strings.xml
        │   ├── values/themes.xml
        │   ├── drawable/ic_launcher_background.xml
        │   ├── drawable/ic_launcher_foreground.xml
        │   └── mipmap-anydpi-v26/ic_launcher.xml
        └── java/com/conley/pixelmask/
            ├── MainActivity.kt      # Compose UI（首页 + 编辑页）
            ├── MainViewModel.kt     # 状态管理 & 业务逻辑
            ├── PrivacyDetector.kt   # ML Kit 人脸/文字检测封装
            └── BitmapProcessor.kt   # 马赛克 & 模糊处理
```

## 核心流程

```mermaid
graph LR
    A[选择照片] --> B[ML Kit 检测]
    B --> C[人脸坐标]
    B --> D[文字坐标]
    C --> E[打码处理]
    D --> E
    E --> F[预览 & 调整]
    F --> G[保存到相册]
```

## 4 个核心文件说明

| 文件 | 职责 | 行数 |
|------|------|------|
| [BitmapProcessor.kt](file:///Users/sun/Projects/test/PixelMask/app/src/main/java/com/conley/pixelmask/BitmapProcessor.kt) | 马赛克（像素平均色块）& 快速模糊（缩放法） | ~100 |
| [PrivacyDetector.kt](file:///Users/sun/Projects/test/PixelMask/app/src/main/java/com/conley/pixelmask/PrivacyDetector.kt) | 封装 ML Kit API，coroutine 化，带 bounding box 扩展 | ~80 |
| [MainViewModel.kt](file:///Users/sun/Projects/test/PixelMask/app/src/main/java/com/conley/pixelmask/MainViewModel.kt) | 状态机：Idle → Loading → Ready ⇄ Saved → Error | ~180 |
| [MainActivity.kt](file:///Users/sun/Projects/test/PixelMask/app/src/main/java/com/conley/pixelmask/MainActivity.kt) | Compose UI：渐变首页、编辑器、控制面板 | ~540 |

## 关键技术选择

- **ML Kit 人脸检测** (`com.google.mlkit:face-detection:16.1.7`)
  - `PERFORMANCE_MODE_FAST` 追求速度
  - `minFaceSize = 0.1f` 检测小脸
- **ML Kit 文字识别** (`play-services-mlkit-text-recognition:19.0.1`)
  - 识别车牌、截图中的敏感文字
- **马赛克实现**：逐 block 取 RGB 平均色后填充（无第三方依赖）
- **快速模糊实现**：缩小 → 放大 = 视觉模糊（比 RenderScript 更轻量）
- **Compose Photo Picker**：`ActivityResultContracts.PickVisualMedia()`，无需 READ_EXTERNAL_STORAGE

## 下一步可做的事

1. 在 Android Studio 中打开 `PixelMask` 目录，Sync Gradle
2. 连接真机或启动模拟器运行
3. 选择一张有人脸或文字的照片测试

> [!TIP]
> ML Kit 模型会在首次运行时通过 Google Play Services 动态下载，**需要设备上有 Google Play 服务**。模拟器建议使用带 Google APIs 的镜像。
