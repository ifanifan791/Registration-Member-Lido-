package com.example.lidoapps.camera;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class OverlayView extends View {

    private Paint maskPaint;
    private Paint clearPaint;
    private Paint borderPaint;
    private RectF frameRect;

    public OverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {

        // Mask hitam semi transparan
        maskPaint = new Paint();
        maskPaint.setColor(Color.BLACK);
        maskPaint.setAlpha(160);

        // Clear paint untuk menghapus area frame
        clearPaint = new Paint();
        clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

        // Garis bingkai
        borderPaint = new Paint();
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(6f);

        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);

        float previewWidth = w;
        float previewHeight = h;

        // Perbesar bingkai 88% dari lebar layar
        float frameWidth = previewWidth * 0.88f;
        float frameHeight = frameWidth / 1.58f;

        // Jika terlalu tinggi, sesuaikan dengan tinggi layar
        if (frameHeight > previewHeight * 0.70f) {
            frameHeight = previewHeight * 0.70f;
            frameWidth = frameHeight * 1.58f;
        }

        // POSISI TEPAT DI TENGAH (HORIZONTAL & VERTICAL)
        float left = (previewWidth - frameWidth) / 2f;
        float top = (previewHeight - frameHeight) / 2f;
        float right = left + frameWidth;
        float bottom = top + frameHeight;

        frameRect = new RectF(left, top, right, bottom);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // 1. Render overlay hitam
        canvas.drawRect(0, 0, getWidth(), getHeight(), maskPaint);

        if (frameRect != null) {
            // 2. Clear area bingkai
            canvas.drawRect(frameRect, clearPaint);

            // 3. Garis bingkai
            canvas.drawRect(frameRect, borderPaint);
        }
    }
}
