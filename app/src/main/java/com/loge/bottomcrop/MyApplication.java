package com.loge.bottomcrop;

import android.app.Application;
import android.os.Build;
import android.os.Environment;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // 捕获全局未处理异常
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                // 生成日志内容
                StringBuilder sb = new StringBuilder();
                sb.append("崩溃时间: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date())).append("\n");
                sb.append("错误信息: ").append(throwable.getMessage()).append("\n\n");
                sb.append(android.util.Log.getStackTraceString(throwable));

                // 写入 Pictures/底部裁剪/crash_log_xxx.txt
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "底部裁剪");
                if (!dir.exists()) dir.mkdirs();

                String fileName = "crash_log_" + System.currentTimeMillis() + ".txt";
                File file = new File(dir, fileName);
                FileOutputStream fos = new FileOutputStream(file);
                fos.write(sb.toString().getBytes());
                fos.close();
            } catch (Exception e) {
                // 如果写日志失败，忽略，避免死循环
            }

            // 继续默认的系统崩溃处理
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });
    }
}