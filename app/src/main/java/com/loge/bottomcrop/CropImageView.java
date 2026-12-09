package com.loge.bottomcrop;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

public class CropImageView extends AppCompatImageView {

    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    private final Paint maskPaint;
    private final Paint linePaint;

    // 裁剪比例 0.0 ~ 1.0
    private float cropPercent = 0.5f;
    private boolean isDraggingLine = false;
    private float lastY;

    private OnCropPercentChangedListener listener;

    public interface OnCropPercentChangedListener {
        void onCropPercentChanged(float percent);
    }

    public void setOnCropPercentChangedListener(OnCropPercentChangedListener listener) {
        this.listener = listener;
    }

    public CropImageView(Context context) {
        this(context, null);
    }

    public CropImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());

        maskPaint = new Paint();
        maskPaint.setColor(0x99000000); // 半透明黑色遮罩
        maskPaint.setStyle(Paint.Style.FILL);

        linePaint = new Paint();
        linePaint.setColor(Color.RED);
        linePaint.setStrokeWidth(5f);
        linePaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        initMatrix();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        initMatrix();
    }

    // 初始化图片居中显示
    private void initMatrix() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0) return;
        float w = getWidth();
        float h = getHeight();
        float dw = d.getIntrinsicWidth();
        float dh = d.getIntrinsicHeight();
        float scale = Math.min(w / dw, h / dh);
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate((w - dw * scale) / 2f, (h - dh * scale) / 2f);
        setImageMatrix(matrix);
    }

    // 获取当前图片在 View 中实际显示的矩形边界
    private android.graphics.RectF getImageBounds() {
        android.graphics.RectF bounds = new android.graphics.RectF();
        android.graphics.drawable.Drawable d = getDrawable();
        if (d != null) {
            bounds.set(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
            matrix.mapRect(bounds); // 将原始坐标映射到当前缩放/平移后的坐标
        }
        return bounds;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        android.graphics.RectF bounds = getImageBounds();
        if (bounds.isEmpty()) return;

        // 每次重绘时读取用户设置的颜色，默认红色
        android.content.SharedPreferences prefs = getContext().getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE);
        int lineColor = prefs.getInt("line_color", 0xFFFF0000);
        linePaint.setColor(lineColor);

        float lineY = bounds.bottom - (bounds.height() * cropPercent);
        canvas.drawRect(bounds.left, lineY, bounds.right, bounds.bottom, maskPaint);
        canvas.drawLine(bounds.left, lineY, bounds.right, lineY, linePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        android.graphics.RectF bounds = getImageBounds();
        if (bounds.isEmpty()) return super.onTouchEvent(event);

        // 当前红线的 Y 坐标
        float lineY = bounds.bottom - (bounds.height() * cropPercent);

        // 1. 优先判断是否在拖拽裁剪线
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            // 触摸点距离线 80 像素以内，且是单指
            if (Math.abs(event.getY() - lineY) < 80 && event.getPointerCount() == 1) {
                isDraggingLine = true;
                lastY = event.getY();
                return true;
            }
        }

        if (isDraggingLine) {
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                float deltaY = event.getY() - lastY;
                lastY = event.getY();

                // 手指期望的新红线位置
                float newLineY = lineY + deltaY;

                // 限制：红线只能在图片的上边缘和下边缘之间移动
                newLineY = Math.max(bounds.top, Math.min(newLineY, bounds.bottom));

                // 根据新的红线位置，反算百分比
                cropPercent = (bounds.bottom - newLineY) / bounds.height();

                // 防止裁剪 100% 导致图片 0 像素，UI 上最多显示 99.99%
                if (cropPercent > 0.9999f) cropPercent = 0.9999f;
                if (cropPercent < 0f) cropPercent = 0f;

                invalidate(); // 触发重绘
                if (listener != null) {
                    listener.onCropPercentChanged(cropPercent);
                }
                return true;
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                isDraggingLine = false;
                return true;
            }
        }

        // 2. 如果没碰到裁剪线，交给缩放和平移处理
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float scaleFactor = detector.getScaleFactor();
            matrix.postScale(scaleFactor, scaleFactor, detector.getFocusX(), detector.getFocusY());
            setImageMatrix(matrix);
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
            matrix.postTranslate(-distanceX, -distanceY);
            setImageMatrix(matrix);
            return true;
        }
    }

    public float getCropPercent() {
        return cropPercent;
    }
}