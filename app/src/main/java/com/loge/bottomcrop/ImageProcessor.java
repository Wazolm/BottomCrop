package com.loge.bottomcrop;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.exifinterface.media.ExifInterface;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ImageProcessor {

    public interface ProgressListener {
        void onProgress(int current, int total, int successCount, int failCount, String currentFileName);
        void onFinished(int successCount, int failCount, List<String> failLogs);
    }

    // 处理入口
    public static void startProcessing(Context context, List<ImageItem> items, float cropPercent, ProgressListener listener) {
        new Thread(() -> {
            int successCount = 0;
            int failCount = 0;
            java.util.List<String> failLogs = new java.util.ArrayList<>();

            // 创建日志文件
            StringBuilder logBuilder = new StringBuilder();
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            logBuilder.append("底部剪裁处理日志 - ").append(timeStamp).append("\n\n");

            for (int i = 0; i < items.size(); i++) {
                ImageItem item = items.get(i);
                if (listener != null) {
                    listener.onProgress(i, items.size(), successCount, failCount, item.getFileName());
                }

                String error = processSingleImage(context, item.getUri(), item.getFileName(), cropPercent);
                if (error == null) {
                    successCount++;
                } else {
                    failCount++;
                    failLogs.add(item.getFileName() + " : " + error);
                    logBuilder.append("失败 - ").append(item.getFileName()).append(" : ").append(error).append("\n");
                }
            }

            // 写入私有目录日志
            writeLog(context, logBuilder.toString());

            if (listener != null) {
                listener.onFinished(successCount, failCount, failLogs);
            }
        }).start();
    }

    private static String processSingleImage(Context context, Uri uri, String originalName, float cropPercent) {
        try {
            ContentResolver resolver = context.getContentResolver();
            Bitmap bitmap;
            int orientation = ExifInterface.ORIENTATION_NORMAL;

            // 1. 只打开一次流，同时提取 EXIF 和 Bitmap
            try (java.io.InputStream is = resolver.openInputStream(uri)) {
                if (is == null) return "无法读取文件流";

                // 使用缓冲流支持标记重置
                java.io.BufferedInputStream bis = new java.io.BufferedInputStream(is);
                // 标记起始点，预留 2MB 缓冲（足够读取大部分 EXIF 头）
                bis.mark(2 * 1024 * 1024);

                // 提取 EXIF
                try {
                    ExifInterface exif = new ExifInterface(bis);
                    orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // 重置流指针到开头，开始解码图片
                bis.reset();
                bitmap = BitmapFactory.decodeStream(bis);
            }

            if (bitmap == null) return "格式不支持或无法解析";

            // 2. 处理 EXIF 旋转
            if (orientation != ExifInterface.ORIENTATION_NORMAL) {
                bitmap = rotateBitmap(bitmap, orientation);
            }

            // 3. 填充白底
            Bitmap whiteBgBitmap = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(whiteBgBitmap);
            canvas.drawColor(Color.WHITE);
            canvas.drawBitmap(bitmap, 0, 0, null);
            bitmap.recycle();
            bitmap = whiteBgBitmap;

            // 4. 计算裁剪高度 (确保至少保留 1px)
            int originalHeight = bitmap.getHeight();
            int cropPixels = Math.round(originalHeight * cropPercent);
            int targetHeight = originalHeight - cropPixels;
            if (targetHeight < 1) targetHeight = 1;

            Bitmap croppedBitmap;
            if (targetHeight == originalHeight) {
                croppedBitmap = bitmap;
            } else {
                croppedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), targetHeight);
                bitmap.recycle();
            }

            // 5. 生成文件名（如果原本已带 _cropped，直接替换而不是追加）
            String baseName = originalName;
            int dotIndex = originalName.lastIndexOf('.');
            if (dotIndex > 0) baseName = originalName.substring(0, dotIndex);

            String newFileName;
            if (baseName.endsWith("_cropped")) {
                newFileName = baseName + ".jpg";
            } else {
                newFileName = baseName + "_cropped.jpg";
            }

            // 6. 保存文件
            boolean saved;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saved = saveToMediaStore(context, croppedBitmap, newFileName);
            } else {
                saved = saveToLegacyStorage(context, croppedBitmap, newFileName);
            }

            croppedBitmap.recycle();
            return saved ? null : "文件保存失败";

        } catch (OutOfMemoryError e) {
            return "内存不足";
        } catch (SecurityException e) {
            return "权限被拒绝，请尝试重新选择图片";
        } catch (Exception e) {
            e.printStackTrace();
            return "处理异常: " + e.getMessage();
        }
    }

    // EXIF 旋转
    private static Bitmap rotateBitmap(Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: matrix.postRotate(90); break;
            case ExifInterface.ORIENTATION_ROTATE_180: matrix.postRotate(180); break;
            case ExifInterface.ORIENTATION_ROTATE_270: matrix.postRotate(270); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrix.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrix.postScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: matrix.postRotate(90); matrix.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: matrix.postRotate(270); matrix.postScale(-1, 1); break;
            default: return bitmap;
        }
        Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        if (rotated != bitmap) bitmap.recycle();
        return rotated;
    }

    // Android 10+ (API 29+) 使用 MediaStore 保存
    private static boolean saveToMediaStore(Context context, Bitmap bitmap, String fileName) {
        ContentResolver resolver = context.getContentResolver();
        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String relativePath = Environment.DIRECTORY_PICTURES + "/底部剪裁";

        // 1. 先尝试删除已存在的同名文件（实现覆盖效果）
        try {
            String selection = MediaStore.Images.Media.DISPLAY_NAME + "=? AND " +
                    MediaStore.Images.Media.RELATIVE_PATH + " LIKE ?";
            // 使用 LIKE 加上通配符，以兼容不同厂商 ROM 对 RELATIVE_PATH 末尾斜杠的处理差异
            String[] selectionArgs = new String[]{fileName, relativePath + "%"};
            resolver.delete(collection, selection, selectionArgs);
        } catch (Exception e) {
            e.printStackTrace(); // 如果删除失败不影响后续插入
        }

        // 2. 插入新文件
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, relativePath);

        Uri uri = resolver.insert(collection, values);
        if (uri == null) return false;

        try (OutputStream os = resolver.openOutputStream(uri)) {
            return bitmap.compress(Bitmap.CompressFormat.JPEG, 95, os);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // Android 9 (API 28) 使用传统目录并通知相册
    private static boolean saveToLegacyStorage(Context context, Bitmap bitmap, String fileName) {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "底部剪裁");
        if (!dir.exists() && !dir.mkdirs()) return false;

        File file = new File(dir, fileName);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            boolean success = bitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos);
            if (success) {
                MediaScannerConnection.scanFile(context, new String[]{file.getAbsolutePath()}, null, null);
            }
            return success;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // 写入日志至应用私有目录
    private static void writeLog(Context context, String logContent) {
        try {
            File logDir = new File(context.getExternalFilesDir(null), "logs");
            if (!logDir.exists()) logDir.mkdirs();
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File logFile = new File(logDir, "crop_log_" + timeStamp + ".txt");
            try (FileOutputStream fos = new FileOutputStream(logFile)) {
                fos.write(logContent.getBytes());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}