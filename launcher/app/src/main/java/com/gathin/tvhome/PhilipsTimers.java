package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalTime;
import java.util.Locale;

final class PhilipsTimers {
    private static final int MAX_MINUTES = 180;
    private static final int[] COUNTDOWNS = {1, 15, 30, 60, 90, 120, 180};
    private final Activity activity;
    private final TwoRowHome home;

    PhilipsTimers(Activity activity, TwoRowHome home) {
        this.activity = activity;
        this.home = home;
    }

    static boolean isSupported() {
        return "PH1M_EA_9970A".equals(Build.DEVICE);
    }

    void show(Runnable parent) {
        TwoRowHome.Menu menu = menu("定時與鬧鐘", "← 或返回鍵回上一層", parent);
        menu.add("倒數關機", () -> chooseCountdown(parent));
        menu.add("指定時間關機（3 小時內）", () -> chooseTime(parent));
        menu.add("取消關機計時", () -> {
            if (startTimer(0)) menu.close();
        });
        menu.add("日出喚醒鬧鐘", () -> {
            menu.close();
            openSunrise();
        });
        menu.show();
    }

    private TwoRowHome.Menu menu(String title, String instructions, Runnable parent) {
        TwoRowHome.Menu menu = home.new Menu(title, instructions);
        menu.compact = true;
        menu.cancelTo = parent;
        return menu;
    }

    private void chooseCountdown(Runnable parent) {
        TwoRowHome.Menu menu = menu("倒數關機", "選擇待機倒數時間", () -> show(parent));
        for (int minutes : COUNTDOWNS) {
            menu.add(minutes + " 分鐘後待機", () -> {
                if (startTimer(minutes)) menu.close();
            });
        }
        menu.show();
    }

    private void chooseTime(Runnable parent) {
        Runnable back = () -> show(parent);
        TwoRowHome.Menu menu = menu("指定時間關機", "左右切換時、分，上下調整，按確認前往套用", back);
        menu.preferredHeight = 365;
        menu.navigateLeft = true;
        LocalTime initial = LocalTime.now().plusMinutes(15);
        Wheel hours = new Wheel("時", 24, initial.getHour());
        Wheel minutes = new Wheel("分", 60, initial.getMinute());
        LinearLayout columns = new LinearLayout(activity);
        columns.setPadding(0, dp(8), 0, dp(8));
        columns.addView(hours.column, new LinearLayout.LayoutParams(0, -2, 1));
        columns.addView(minutes.column, new LinearLayout.LayoutParams(0, -2, 1));
        menu.items.addView(columns, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.END);
        TextView apply = home.button("確認", () -> {
            LocalTime now = LocalTime.now();
            int delay = Math.floorMod(hours.value * 60 + minutes.value
                    - now.getHour() * 60 - now.getMinute(), 1440);
            if (delay < 1 || delay > MAX_MINUTES) {
                notifyUser("請選擇接下來 3 小時內的時間。");
            } else if (startTimer(delay)) {
                menu.close();
            }
        });
        TextView cancel = home.button("取消", back);
        actions.addView(apply, new LinearLayout.LayoutParams(dp(100), dp(42)));
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(dp(100), dp(42));
        cancelParams.leftMargin = dp(8);
        actions.addView(cancel, cancelParams);
        menu.panel.addView(actions, new LinearLayout.LayoutParams(-1, -2));

        hours.bind(back, minutes.column::requestFocus, apply::requestFocus);
        minutes.bind(hours.column::requestFocus, apply::requestFocus, apply::requestFocus);
        apply.setOnKeyListener((view, key, event) -> handleFocusKey(key, event,
                minutes.column::requestFocus, cancel::requestFocus, minutes.column::requestFocus));
        cancel.setOnKeyListener((view, key, event) -> handleFocusKey(key, event,
                apply::requestFocus, () -> {}, minutes.column::requestFocus));
        menu.initialFocus = hours.column;
        menu.show();
    }

    private boolean handleFocusKey(int key, KeyEvent event, Runnable left, Runnable right, Runnable up) {
        Runnable action;
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT: action = left; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: action = right; break;
            case KeyEvent.KEYCODE_DPAD_UP: action = up; break;
            default: return false;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) action.run();
        return true;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private final class Wheel {
        final LinearLayout column = new LinearLayout(activity);
        final TextView[] numbers = new TextView[5];
        final String title;
        final int limit;
        int value;

        Wheel(String title, int limit, int initial) {
            this.title = title;
            this.limit = limit;
            value = initial;
            column.setOrientation(LinearLayout.VERTICAL);
            column.setFocusable(true);
            column.setPadding(dp(5), 0, dp(5), 0);
            TextView label = centeredText(15);
            label.setText(title);
            column.addView(label, new LinearLayout.LayoutParams(-1, dp(27)));
            for (int i = 0; i < numbers.length; i++) {
                numbers[i] = centeredText(i == 2 ? 28 : 19);
                column.addView(numbers[i], new LinearLayout.LayoutParams(-1, dp(i == 2 ? 52 : 32)));
            }
            column.setOnFocusChangeListener((view, focused) -> render());
            render();
        }

        private TextView centeredText(int size) {
            TextView text = new TextView(activity);
            text.setGravity(Gravity.CENTER);
            text.setTextSize(size);
            text.setTextColor(Color.WHITE);
            return text;
        }

        private void render() {
            for (int i = 0; i < numbers.length; i++) {
                int displayed = Math.floorMod(value + i - 2, limit);
                numbers[i].setText(String.format(Locale.ROOT, "%02d", displayed));
                numbers[i].setAlpha(i == 2 ? 1f : (i == 1 || i == 3 ? .63f : .36f));
            }
            TextView selected = numbers[2];
            selected.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            GradientDrawable band = new GradientDrawable();
            band.setCornerRadius(dp(8));
            band.setColor(column.hasFocus() ? 0xff325f88 : 0xff353b44);
            if (column.hasFocus()) band.setStroke(dp(2), 0xffcee8ff);
            selected.setBackground(band);
            column.setContentDescription(title + " " + selected.getText());
        }

        void bind(Runnable left, Runnable right, Runnable confirm) {
            column.setOnClickListener(view -> confirm.run());
            column.setOnKeyListener((view, key, event) -> {
                if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN) {
                        value = Math.floorMod(value + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1), limit);
                        render();
                    }
                    return true;
                }
                return handleFocusKey(key, event, left, right, confirm);
            });
        }
    }

    private boolean startTimer(int minutes) {
        Intent intent = new Intent("org.droidtv.action.SET_SLEEP_TIMER")
                .setClassName("org.droidtv.settings", "org.droidtv.settings.SleepTimerService")
                .putExtra("value", minutes);
        try {
            if (activity.startService(intent) != null) {
                HomeKeyService service = HomeKeyService.running;
                boolean shown = service != null && service.showStandbyCountdown(minutes);
                if (minutes == 0) notifyUser("已取消關機計時");
                else if (!shown) notifyUser("已設定關機計時。啟用「主畫面鍵」服務即可顯示浮層。");
                return true;
            }
        } catch (SecurityException | IllegalStateException exception) {
            android.util.Log.w("PhilipsTimers", "Unable to start the native timer", exception);
        }
        notifyUser("無法設定原廠關機計時器。");
        return false;
    }

    private void openSunrise() {
        try {
            activity.startActivity(new Intent().setClassName(
                    "org.droidtv.sunrise", "org.droidtv.sunrise.SettingsActivity"));
        } catch (ActivityNotFoundException | SecurityException exception) {
            notifyUser("無法開啟日出喚醒鬧鐘。");
        }
    }

    private void notifyUser(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
