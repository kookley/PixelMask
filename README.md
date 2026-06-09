# 🛡️ PixelMask (像素面具)

[![Android Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat-square&logo=android)](https://developer.android.com/)
[![Kotlin Version](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org/)
[![Compose UI](https://img.shields.io/badge/Jetpack_Compose-2024.11.00-4285F4.svg?style=flat-square&logo=jetpack)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)

**PixelMask** 是一款专为移动端隐私保护设计的**智能本地图片打码工具 Android App**。应用完全在本地设备端运行，不依赖任何云端服务，并且**完全不申请网络（INTERNET）权限**，从而在物理层面彻底杜绝了照片和隐私数据泄露的风险。

同时，应用深度融合了 **赛博朋克 (Cyberpunk) / Synthwave** 视觉美学，重塑了极具科幻冲击感的交互体验。

---

## ✨ 核心亮点

*   **🔒 100% 离线本地安全**：完全不申请网络权限（No `INTERNET` permission），从底层确保图片绝不上传，所有隐私数据都在你的手机上。
*   **🤖 智能双重隐私检测 (Google ML Kit)**：
    *   **人脸检测**：快速识别合照、自拍中的人脸并进行一键像素化。
    *   **文本检测**：自动定位车牌、屏幕截图中的敏感文字、账号、姓名并遮盖。
*   **🎨 赛博朋克视觉艺术 (Cyberpunk Aesthetics)**：
    *   **3D 纵深透视网格地平线**（带纵向运动呼吸动画）。
    *   **发光机甲斜切容器**与磨砂毛玻璃透光控制面板。
    *   **霓虹动态渐变扫光边框**（桃红/电光青/荧光黄三色设计系统）。
*   **🎯 极致手势流打码 (Zoom/Pan & Scrub)**：
    *   **手势分流拦截**：完美分流单指马赛克涂抹/矩形选区与双指手势平移缩放。
    *   **逆变换投影算法**：实现在任何缩放比例和拖拽位置下，涂抹的画笔轨迹在真实图片像素上绝对精准，无漂移错位。
    *   **微弹动效提示**：智能判断手动模式浮现磨砂手势提示药丸，支持双击一键复位。

---

## 📂 工程结构

```
PixelMask/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml   # ⚠️ 无网络权限声明
│   │   ├── res/
│   │   │   ├── values/themes.xml  # 赛博朋克透明状态栏样式
│   │   │   ├── drawable/          # 赛博小丑机器人桌面图标
│   │   │   └── ...
│   │   └── java/com/conley/pixelmask/
│   │       ├── MainActivity.kt    # Compose 渲染层（3D 首页与编辑器）
│   │       ├── MainViewModel.kt   # 业务状态机（保存至本地相册）
│   │       ├── PrivacyDetector.kt # ML Kit 本地推理封装
│   │       └── BitmapProcessor.kt # 高性能马赛克与高斯模糊像素处理
└── settings.gradle.kts
```

---

## 🛠️ 下一步开发与运行

1.  **打开项目**：使用 Android Studio 打开 `PixelMask` 目录。
2.  **Gradle 同步**：项目配置为 Gradle 8.9，支持自动 Sync。
3.  **运行要求**：
    *   **Android 7.0 (API 24) 及以上**。
    *   ML Kit 人脸与文字检测模型首次运行时，会通过 Google Play Services 动态下载。**请使用带有 Google APIs 的真机或模拟器运行**。

---

## 📄 许可证

本项目基于 **MIT 许可证** 开源 - 详情见 [LICENSE](LICENSE) 文件。
