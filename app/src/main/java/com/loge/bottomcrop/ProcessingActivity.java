package com.loge.bottomcrop;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class ProcessingActivity extends AppCompatActivity implements ImageProcessor.ProgressListener {

    private ProgressBar progressBar;
    private TextView tvTitle, tvInfo, tvFailLogs;
    private Button btnBack;

    private boolean isProcessing = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_processing);

        progressBar = findViewById(R.id.progress_bar);
        tvTitle = findViewById(R.id.tv_processing_title);
        tvInfo = findViewById(R.id.tv_processing_info);
        tvFailLogs = findViewById(R.id.tv_fail_logs);
        btnBack = findViewById(R.id.btn_back);

        // 接收数据（改回 Parcelable）
        java.util.ArrayList<ImageItem> items = getIntent().getParcelableArrayListExtra("items");
        float percent = getIntent().getFloatExtra("crop_percent", 0.5f);

        if (items != null) {
            ImageProcessor.startProcessing(this, items, percent, this);
        } else {
            finish();
        }

        btnBack.setOnClickListener(v -> finish());
    }

    @Override
    public void onProgress(int current, int total, int successCount, int failCount, String currentFileName) {
        runOnUiThread(() -> {
            progressBar.setMax(total);
            progressBar.setProgress(current);
            tvInfo.setText(getString(R.string.status_processing, currentFileName, current, total));
        });
    }

    @Override
    public void onFinished(int successCount, int failCount, List<String> failLogs) {
        runOnUiThread(() -> {
            isProcessing = false; // 处理结束

            tvTitle.setText(R.string.process_complete);
            tvInfo.setText(getString(R.string.status_result, successCount, failCount));

            // 强制将进度条设置为满格，消除视觉瑕疵
            progressBar.setProgress(progressBar.getMax());

            btnBack.setVisibility(View.VISIBLE);

            if (!failLogs.isEmpty()) {
                tvFailLogs.setVisibility(View.VISIBLE);

                // 让 TextView 支持手指上下滑动
                tvFailLogs.setMovementMethod(new android.text.method.ScrollingMovementMethod());

                StringBuilder sb = new StringBuilder(getString(R.string.fail_list));
                for (String log : failLogs) {
                    sb.append(log).append("\n");
                }
                tvFailLogs.setText(sb.toString());
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (isProcessing) {
            // 如果还在处理中，提示用户并拦截返回操作
            Toast.makeText(this, R.string.background_processing, Toast.LENGTH_SHORT).show();
        } else {
            // 如果处理已经完成，正常执行返回
            super.onBackPressed();
        }
    }
}