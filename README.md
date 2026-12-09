**中文** | [English](./README.en.md)

# 底部剪裁 (Bottom Crop)

**底部剪裁 (Bottom Crop)** 是一款完全离线、轻量级的 Android 批量图片底部裁剪工具。非常适合批量去除截图或视频截图底部的多余 UI 元素、水印或黑边。

## 核心特性
* **完全离线与隐私保护**：未申请 `INTERNET` 权限，无任何联网 SDK，绝不上传或收集您的任何数据。
* **批量处理**：支持一次性选择最多 100 张图片。
* **直观的预览**：支持双指缩放、单指平移，拖动红线实时预览裁剪比例。
* **智能处理**：
  * 自动根据 EXIF 信息校正图片方向。
  * 保存前自动将 PNG/WebP 的透明背景填充为白色。
  * 统一压缩为 JPEG（质量 95）以节省空间。
  * 彻底清除所有 EXIF 和 ICC 色彩配置信息。
* **自动保存**：裁剪后的图片自动保存至手机相册的 `Pictures/底部裁剪/` 目录。重名自动覆盖。
* **系统兼容**：完美适配 Android 9 (直接写入) 及 Android 10+ (MediaStore) 的存储机制。
* **多语言支持**：内置简体中文与英文。

## 技术栈
* **开发语言**：Java
* **UI 框架**：XML Layouts
* **最低支持版本**：SDK 28 (Android 9.0)
* **目标版本**：Target SDK 28
* **图片处理**：自定义手势 View，系统原生 Bitmap 与 ExifInterface。

## 如何构建
1. 克隆本仓库：
   `git clone https://github.com/Wazolm/BottomCrop.git`
2. 使用 Android Studio 打开项目。
3. 同步 Gradle 并在真机或模拟器上运行。

## 隐私声明
本应用不需要联网。所有图片处理均在您的设备本地完成，绝不收集、上传或分享任何个人数据。

## 许可证
本项目遵循 MIT 许可证协议 - 详情请参阅 [LICENSE](LICENSE) 文件。