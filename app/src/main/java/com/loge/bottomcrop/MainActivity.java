package com.loge.bottomcrop;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private Button btnSelectImages;
    private RecyclerView recyclerView;
    private ImageThumbnailAdapter adapter;

    // 新增的界面控件
    private LinearLayout llTopContent;
    private TextView tvTip, tvBottomAction, ivSettings;
    private boolean isSelectionMode = false;

    private final List<ImageItem> imageItems = new ArrayList<>();
    private float pendingPercent = 0.5f; // 用于记住裁剪比例，防止权限请求后丢失

    // 选图回调
    private final ActivityResultLauncher<Intent> pickImagesLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    imageItems.clear();

                    List<Uri> uris = new ArrayList<>();
                    if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        if (count > 100) {
                            Toast.makeText(this, R.string.most_100_already_100, Toast.LENGTH_LONG).show();
                            count = 100;
                        }
                        for (int i = 0; i < count; i++) {
                            uris.add(data.getClipData().getItemAt(i).getUri());
                        }
                    } else if (data.getData() != null) {
                        uris.add(data.getData());
                    }

                    for (Uri uri : uris) {
                        try {
                            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}

                        String fileName = getFileNameFromUri(uri);
                        imageItems.add(new ImageItem(uri, fileName));
                    }

                    Collections.sort(imageItems, (o1, o2) ->
                            naturalCompare(o1.getFileName(), o2.getFileName()));

                    if (!imageItems.isEmpty()) {
                        adapter.notifyDataSetChanged();
                        // 选图成功，切换界面状态为“已选图”
                        updateUiState(true);
                    }
                }
            }
    );

    // 裁剪参考图回调
    private final ActivityResultLauncher<Intent> cropReferenceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    float percent = result.getData().getFloatExtra("crop_percent", 0.5f);
                    int p = Math.round(percent * 100);
                    showConfirmDialog(p);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化控件
        btnSelectImages = findViewById(R.id.btn_select_images);
        recyclerView = findViewById(R.id.recycler_view);
        llTopContent = findViewById(R.id.ll_top_content);
        tvTip = findViewById(R.id.tv_tip);
        tvBottomAction = findViewById(R.id.tv_bottom_action);
        ivSettings = findViewById(R.id.iv_settings);

        // 初始化 RecyclerView
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new ImageThumbnailAdapter(imageItems, item -> {
            Intent intent = new Intent(MainActivity.this, CropReferenceActivity.class);
            intent.setData(item.getUri());
            cropReferenceLauncher.launch(intent);
        });
        recyclerView.setAdapter(adapter);

        // 按钮点击事件
        btnSelectImages.setOnClickListener(v -> openImagePicker());

        ivSettings.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
        });

        tvBottomAction.setOnClickListener(v -> {
            if (isSelectionMode) {
                // 清空已选图片，恢复初始状态
                imageItems.clear();
                adapter.notifyDataSetChanged();
                updateUiState(false);
            } else {
                // 初始状态下，点击显示隐私说明
                showPrivacyDialog();
            }
        });
    }

    // 核心方法：控制界面在“初始状态”和“已选图状态”之间切换
    private void updateUiState(boolean hasImages) {
        isSelectionMode = hasImages;
        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) llTopContent.getLayoutParams();

        if (hasImages) {
            // --- 切换到选图后的状态 ---
            params.removeRule(RelativeLayout.CENTER_IN_PARENT);
            params.addRule(RelativeLayout.ALIGN_PARENT_TOP, 1);
            // 关键：让顶部内容与设置按钮在顶部对齐（垂直居中）
            params.addRule(RelativeLayout.ALIGN_TOP, R.id.iv_settings);
            // 如果还有偏差，可以加个负的 topMargin 微调，比如：params.topMargin = 8;
            llTopContent.setLayoutParams(params);

            btnSelectImages.setVisibility(android.view.View.GONE);
            tvTip.setVisibility(android.view.View.VISIBLE);
            recyclerView.setVisibility(android.view.View.VISIBLE);
            tvBottomAction.setText(R.string.clean_selected_image);
            tvBottomAction.setTextColor(0xFFD32F2F); // 红色
        } else {
            // --- 恢复到初始状态 ---
            params.removeRule(RelativeLayout.ALIGN_PARENT_TOP);
            params.removeRule(RelativeLayout.ALIGN_TOP);
            params.removeRule(RelativeLayout.BELOW);
            params.addRule(RelativeLayout.CENTER_IN_PARENT, 1);
            llTopContent.setLayoutParams(params);

            btnSelectImages.setVisibility(android.view.View.VISIBLE);
            tvTip.setVisibility(android.view.View.GONE);
            recyclerView.setVisibility(android.view.View.GONE);
            tvBottomAction.setText(R.string.privacy_policy);
            tvBottomAction.setTextColor(0xFF1976D2); // 蓝色
        }
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pickImagesLauncher.launch(intent);
    }

    private String getFileNameFromUri(Uri uri) {
        String result = "unknown.jpg";
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1) {
                    result = cursor.getString(nameIndex);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    private int naturalCompare(String str1, String str2) {
        Pattern pattern = Pattern.compile("(\\d+|\\D+)");
        Matcher m1 = pattern.matcher(str1);
        Matcher m2 = pattern.matcher(str2);
        while (m1.find() && m2.find()) {
            String p1 = m1.group();
            String p2 = m2.group();
            if (Character.isDigit(p1.charAt(0)) && Character.isDigit(p2.charAt(0))) {
                if (p1.length() != p2.length()) {
                    return Integer.compare(p1.length(), p2.length());
                }
                int comp = p1.compareTo(p2);
                if (comp != 0) return comp;
            } else {
                int comp = p1.compareTo(p2);
                if (comp != 0) return comp;
            }
        }
        return str1.compareTo(str2);
    }

    private void showPrivacyDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.privacy_policy)
                .setMessage(getString(R.string.dialog_offline_info))
                .setPositiveButton(R.string.affirmative, null)
                .show();
    }

    private void showConfirmDialog(int percent) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.crop_confirmed)
                .setMessage(getString(R.string.dialog_crop_info, percent, imageItems.size()))
                .setPositiveButton(R.string.go_on, (dialog, which) -> {
                    // 保存当前比例，防止 Android 9 权限弹窗导致丢失
                    pendingPercent = percent / 100f;
                    checkStoragePermissionAndStart(pendingPercent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void checkStoragePermissionAndStart(float percent) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            startProcessingActivity(percent);
        } else {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startProcessingActivity(percent);
            } else {
                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1001);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @androidx.annotation.NonNull String[] permissions, @androidx.annotation.NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startProcessingActivity(pendingPercent);
            } else {
                Toast.makeText(this, getString(R.string.need_storage_to_save), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startProcessingActivity(float percent) {
        Intent intent = new Intent(this, ProcessingActivity.class);
        intent.putParcelableArrayListExtra("items", new ArrayList<>(imageItems));
        intent.putExtra("crop_percent", percent);
        startActivity(intent);
    }

    // 记录第一次按返回键的时间
    private long firstTime = 0;

    @Override
    public void onBackPressed() {
        // 如果当前处于选图状态，按返回键直接清空并回到初始状态（防误触退出）
        if (isSelectionMode) {
            imageItems.clear();
            adapter.notifyDataSetChanged();
            updateUiState(false);
            return;
        }

        // 如果处于初始状态，则执行“双击退出”逻辑
        long secondTime = System.currentTimeMillis();
        if (secondTime - firstTime > 2000) {
            // 如果两次点击超过 2 秒
            Toast.makeText(this, getString(R.string.press_again_to_exit), Toast.LENGTH_SHORT).show();
            firstTime = secondTime;
        } else {
            // 如果两次点击在 2 秒内，退出应用
            super.onBackPressed();
        }
    }
}