package com.gathin.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import java.util.Locale;

final class StandbyCountdownOverlay {
    private final AccessibilityService service;
    private final WindowManager windows;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::refresh;
    private TextView badge;
    private long deadline;
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            stop();
        }
    };

    StandbyCountdownOverlay(AccessibilityService service) {
        this.service = service;
        windows = service.getSystemService(WindowManager.class);
    }

    boolean start(int minutes) {
        if (badge == null) {
            TextView view = new TextView(service);
            view.setTextColor(Color.WHITE);
            view.setTextSize(16);
            view.setPadding(dp(14), dp(8), dp(14), dp(8));
            view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            GradientDrawable background = new GradientDrawable();
            background.setColor(0xf220242a);
            background.setCornerRadius(dp(11));
            view.setBackground(background);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    -2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.LEFT;
            params.x = dp(26);
            params.y = dp(19);
            params.setTitle("Standby countdown");
            try {
                windows.addView(view, params);
            } catch (WindowManager.BadTokenException | SecurityException exception) {
                android.util.Log.w("StandbyCountdown", "Overlay unavailable", exception);
                return false;
            }
            badge = view;
            service.registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        }
        deadline = SystemClock.elapsedRealtime() + minutes * 60_000L;
        refresh();
        return true;
    }

    private void refresh() {
        handler.removeCallbacks(tick);
        long remaining = deadline - SystemClock.elapsedRealtime();
        if (remaining <= 0) {
            stop();
            return;
        }
        long seconds = (remaining + 999) / 1000;
        badge.setText(String.format(Locale.ROOT, "待機倒數  %02d:%02d:%02d",
                seconds / 3600, seconds / 60 % 60, seconds % 60));
        handler.postDelayed(tick, (remaining - 1) % 1000 + 1);
    }

    void stop() {
        handler.removeCallbacks(tick);
        if (badge == null) return;
        service.unregisterReceiver(screenOff);
        windows.removeViewImmediate(badge);
        badge = null;
    }

    private int dp(int value) {
        return Math.round(value * service.getResources().getDisplayMetrics().density);
    }
}
