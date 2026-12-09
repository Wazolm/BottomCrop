package com.loge.bottomcrop;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.tv_setting_color).setOnClickListener(v -> showColorPickerDialog());

        findViewById(R.id.tv_setting_language).setOnClickListener(v -> {
            String[] languages = {getString(R.string.follow_system),
                    getString(R.string.chinese_simplified),
                    getString(R.string.english)};
            new AlertDialog.Builder(this)
                    .setTitle(R.string.language)
                    .setItems(languages, (dialog, which) -> {
                        // 直接调用静态方法即可，不需要 getDefault()
                        if (which == 0) {
                            // 跟随系统
                            AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.getEmptyLocaleList());
                        } else if (which == 1) {
                            // 简体中文
                            AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags("zh"));
                        } else if (which == 2) {
                            // 英文
                            AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags("en"));
                        }
                        // 重建 Activity 让语言生效
                        recreate();
                    })
                    .show();
        });

        findViewById(R.id.tv_setting_about).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.about_bottom_crop)
                    .setMessage(R.string.about_v1)
                    .setPositiveButton(R.string.confirm, null)
                    .show();
        });
    }

    private void showColorPickerDialog() {
        final String[] colors = {getString(R.string.red),
                getString(R.string.green),
                getString(R.string.blue),
                getString(R.string.yellow),
                getString(R.string.white)};
        final int[] colorValues = {0xFFFF0000, 0xFF00FF00, 0xFF2196F3, 0xFFFFFF00, 0xFFFFFFFF};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.choose_line_color);
        builder.setItems(colors, (dialog, which) -> {
            // 保存到本地配置
            SharedPreferences prefs = getSharedPreferences("app_settings", MODE_PRIVATE);
            prefs.edit().putInt("line_color", colorValues[which]).apply();
            Toast.makeText(this, getString(R.string.toast_color_saved, colors[which]), Toast.LENGTH_SHORT).show();
        });
        builder.show();
    }
}