package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** A fixed, fully visible landscape with a slow layer of drifting mist. */
final class TwilightWallpaper extends View {
    private static final long LOOP_MILLIS = 24_000;
    private static final long FRAME_MILLIS = 40;
    private final Bitmap landscape;
    private final Paint imagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint mist = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF picture = new RectF();
    private long lastFrame;
    private long visibleTime;

    TwilightWallpaper(Context context) {
        super(context);
        landscape = BitmapFactory.decodeResource(getResources(), R.drawable.twilight_wallpaper);
        mist.setShader(new RadialGradient(0, 0, 1,
                new int[]{0x58b1c9e5, 0x30a3beda, 0x00a3beda},
                new float[]{0, 0.52f, 1}, Shader.TileMode.CLAMP));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float scale = Math.min((float) w / landscape.getWidth(), (float) h / landscape.getHeight());
        float width = landscape.getWidth() * scale;
        float height = landscape.getHeight() * scale;
        picture.set((w - width) / 2, (h - height) / 2, (w + width) / 2, (h + height) / 2);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        lastFrame = 0;
        if (visibility == VISIBLE) invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawBitmap(landscape, null, picture, imagePaint);
        long now = SystemClock.uptimeMillis();
        if (lastFrame != 0) visibleTime += now - lastFrame;
        lastFrame = now;
        float phase = (float) (visibleTime % LOOP_MILLIS) / LOOP_MILLIS;
        canvas.save();
        canvas.clipRect(picture.left, picture.top, picture.right, picture.top + picture.height() * 0.43f);
        cloudBank(canvas, phase, 0.23f);
        cloudBank(canvas, (phase + 0.34f) % 1f, 0.32f);
        cloudBank(canvas, (phase + 0.69f) % 1f, 0.275f);
        canvas.restore();
        if (isShown() && getWindowVisibility() == VISIBLE) postInvalidateDelayed(FRAME_MILLIS);
    }

    private void cloudBank(Canvas canvas, float phase, float y) {
        // The entire bank is offscreen at both ends, so a new pass has no visible jump.
        float x = -0.34f + phase * 1.68f;
        wisp(canvas, x - 0.13f, y + 0.025f, 0.17f, 0.038f, 145);
        wisp(canvas, x - 0.035f, y + 0.006f, 0.15f, 0.041f, 185);
        wisp(canvas, x + 0.047f, y - 0.019f, 0.115f, 0.048f, 210);
        wisp(canvas, x + 0.123f, y + 0.009f, 0.135f, 0.034f, 145);
    }

    private void wisp(Canvas canvas, float x, float y, float width, float height, int alpha) {
        mist.setAlpha(alpha);
        canvas.save();
        canvas.translate(picture.left + x * picture.width(),
                picture.top + y * picture.height());
        canvas.scale(width * picture.width(), height * picture.height());
        canvas.drawCircle(0, 0, 1, mist);
        canvas.restore();
    }
}
