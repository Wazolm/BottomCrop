package com.loge.bottomcrop;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;

public class CropReferenceActivity extends AppCompatActivity {

    private CropImageView cropImageView;
    private TextView tvCropHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crop_reference);

        cropImageView = findViewById(R.id.crop_image_view);
        tvCropHint = findViewById(R.id.tv_crop_hint);

        Uri imageUri = getIntent().getData();
        if (imageUri != null) {
            Glide.with(this).load(imageUri).into(cropImageView);
        }

        // 监听拖动，实时更新文字
        cropImageView.setOnCropPercentChangedListener(percent -> {
            int p = Math.round(percent * 100);
            tvCropHint.setText(getString(R.string.will_crop_p, p));
        });

        findViewById(R.id.btn_cancel).setOnClickListener(v -> finish());

        findViewById(R.id.btn_confirm).setOnClickListener(v -> {
            float percent = cropImageView.getCropPercent();
            Intent resultIntent = new Intent();
            resultIntent.putExtra("crop_percent", percent);
            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }
}