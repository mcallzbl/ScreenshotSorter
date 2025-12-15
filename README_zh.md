# ScreenshotSorter — 安卓截图整理器

[English](README.md) | 中文

说明：本项目的“截图整理”功能由 AI 完成实现，并经过人工审阅。

## 概述
将所选目录中的截图（.png/.jpg）按“修改时间 mtime”归档到 `YYYY/MM/DD/` 三级子目录。记忆目录选择（DataStore）、显示进度、支持取消，并可在下次继续（跳过已移动文件）。

## 快速开始
1. 构建：`./gradlew assembleDebug`（或在 Android Studio 运行）。
2. 授权：首次启动授予“管理所有文件”(Android 11+) 权限。
3. 选目录：通过系统目录选择器（SAF）选择截图目录，选择会被记忆，随时可切换。
4. 整理：点击“开始整理”。可随时取消；下次运行会跳过已移动文件。

## 行为与性能
- 范围：仅处理所选根目录下 `.png`/`.jpg` 文件，其它文件不动。
- 规则：目标路径例如 `…/Screenshots/2025/12/15/IMG_1234.jpg`。
- 速度：在本地可直访存储且已授予全量访问时，优先使用 File API 的原子移动（接近重命名速度）；否则回退到 DocumentsContract 移动或 copy+delete（取决于提供方能力）。

## 限制
- 部分文档提供方不保留/不暴露修改时间，可能退化为使用当前时间分桶。
- 跨卷/跨提供方移动速度取决于对方实现，可能较慢。

## 📝 注意事项

- Debug 版本包名后缀为 `.debug`
- 已配置网络权限
- 程序结构很简单，主要用于自用

## 开发
- 模块：`app/`
- 构建：`./gradlew assembleDebug`
- 单元测试：`./gradlew testDebugUnitTest`
- UI/仪器化测试：`./gradlew connectedAndroidTest`

## AI 署名
本仓库的截图整理功能与文档由 AI 创建，并由维护者人工审阅。
