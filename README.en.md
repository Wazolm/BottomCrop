# Bottom Crop (底部剪裁)

**English** | [简体中文](./README.md)

**Bottom Crop** is a fully offline, lightweight Android application designed for batch cropping the bottom of images. It is ideal for removing the extra portion below the subtitles in video screenshots in bulk, and can serve as a preparatory step before stitching long images.

## Features
* **Fully Offline & Privacy-First**: No `INTERNET` permission requested. Zero data collection, zero ads.
* **Batch Processing**: Select up to 100 images at once.
* **Intuitive Preview**: Pinch to zoom, pan to move, and drag the red line to set the exact crop ratio.
* **Smart Processing**: 
  * Auto-rotates images based on EXIF data.
  * Fills transparent backgrounds (PNG/WebP) with white before saving.
  * Compresses to JPEG (Quality 95) to save space.
  * Strips all EXIF and ICC color profiles for privacy.
* **Auto-Save**: Saves cropped images to `Pictures/BottomCrop/` automatically. Overwrites previous results if re-cropped.
* **Storage Compatible**: Adapts to Android 9 (Legacy File API) and Android 10+ (MediaStore API).
* **Multi-language Support**: Supports Simplified Chinese and English.

## Tech Stack
* **Language**: Java
* **UI**: XML Layouts
* **Min SDK**: 28 (Android 9.0)
* **Target SDK**: 28
* **Image Handling**: Custom View for gestures, Android native Bitmap & ExifInterface.

## How to Build
1. Clone this repository:
   `git clone https://github.com/Wazolm/BottomCrop.git`
2. Open the project in Android Studio.
3. Sync Gradle and Run on your device/emulator.

## Privacy Policy
This app does not require internet access. All image processing is done locally on your device. No personal data is ever uploaded or shared.

## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
