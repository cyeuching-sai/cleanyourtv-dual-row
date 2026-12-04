package com.gathin.tvhome;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TextClock;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

final class TwoRowHome extends FrameLayout {
    private static final int BACKGROUND = 0xff20242a;
    private static final int TILE = 0xff353b44;
    private static final int FOCUS = 0xffd8edff;
    private static final String NETFLIX = "com.netflix.ninja";
    private static final String YOUTUBE = "com.google.android.youtube.tv";

    private final Activity activity;
    private final PackageManager packages;
    private final SharedPreferences preferences;
    private final Map<String, App> installed = new LinkedHashMap<>();
    private final List<String> upperOrder;
    private final List<String> lowerOrder;
    private final Set<String> hidden;
    private final Row upper;
    private final Row lower;
    private final TextView arrange;
    private final TextView inputs;
    private final TextView settings;
    private final PhilipsTimers timers;
    private Menu activeMenu;
    private int tileWidth;
    private int tileHeight;
    private View lastHomeFocus;
    private final Runnable recoverFocus = this::ensureVisibleFocus;
    private final ViewTreeObserver.OnGlobalFocusChangeListener watchFocus = (oldFocus, newFocus) -> {
        if (isHomeControl(newFocus)) lastHomeFocus = newFocus;
        else scheduleFocusRecovery();
    };

    TwoRowHome(Activity activity, Consumer<View> openInputs) {
        super(activity);
        this.activity = activity;
        timers = PhilipsTimers.isSupported() ? new PhilipsTimers(activity, this) : null;
        packages = activity.getPackageManager();
        preferences = activity.getSharedPreferences("two_row_home", Activity.MODE_PRIVATE);
        upperOrder = readOrder("upper", NETFLIX + "," + YOUTUBE);
        lowerOrder = readOrder("lower", "");
        hidden = new LinkedHashSet<>(readOrder("hidden", ""));
        setBackgroundColor(BACKGROUND);
        setClipChildren(false);
        setClipToPadding(false);
        addView(new TwilightWallpaper(activity), new LayoutParams(-1, -1));

        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        arrange = button("編排", () -> showEditor(null));
        inputs = button("輸入來源", () -> openInputs.accept(inputButton()));
        settings = button("設定", this::openSettings);
        header.addView(arrange, pillParams());
        header.addView(inputs, pillParams());
        header.addView(settings, pillParams());
        LayoutParams headerParams = new LayoutParams(-2, dp(55), Gravity.TOP | Gravity.END);
        headerParams.setMargins(dp(24), dp(12), dp(26), 0);
        addView(header, headerParams);
        if (timers != null) {
            TextClock clock = new TextClock(activity);
            clock.setFormat12Hour("EEEE  HH:mm");
            clock.setFormat24Hour("EEEE  HH:mm");
            clock.setTextColor(Color.WHITE);
            clock.setTextSize(18);
            clock.setPadding(dp(14), dp(8), dp(14), dp(8));
            clock.setBackground(surface(BACKGROUND, false));
            LayoutParams clockParams = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT);
            clockParams.setMargins(dp(26), 0, 0, dp(22));
            addView(clock, clockParams);
        }
        arrange.setOnKeyListener((view, key, event) -> headerKey(view, key, event));
        inputs.setOnKeyListener((view, key, event) -> headerKey(view, key, event));
        settings.setOnKeyListener((view, key, event) -> headerKey(view, key, event));

        LinearLayout shelves = new LinearLayout(activity);
        shelves.setOrientation(LinearLayout.VERTICAL);
        shelves.setGravity(Gravity.CENTER_HORIZONTAL);
        shelves.setClipChildren(false);
        shelves.setClipToPadding(false);
        LayoutParams shelvesParams = new LayoutParams(-1, -2, Gravity.CENTER_VERTICAL);
        shelvesParams.topMargin = dp(40);
        addView(shelves, shelvesParams);
        upper = new Row(true);
        lower = new Row(false);
        shelves.addView(upper, new LinearLayout.LayoutParams(-1, -2));
        shelves.addView(lower, new LinearLayout.LayoutParams(-1, -2));
        refreshApps();
    }

    View inputButton() {
        return inputs;
    }

    private List<String> readOrder(String key, String defaults) {
        String saved = preferences.getString(key, defaults);
        return saved.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(saved.split(",")));
    }

    private void save() {
        boolean saved = preferences.edit()
                .putString("upper", String.join(",", upperOrder))
                .putString("lower", String.join(",", lowerOrder))
                .putString("hidden", String.join(",", hidden))
                .commit();
        if (!saved) Toast.makeText(activity, "無法儲存編排，請再試一次。", Toast.LENGTH_LONG).show();
    }

    void refreshApps() {
        Map<String, App> found = new HashMap<>();
        for (String category : Arrays.asList(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo info : packages.queryIntentActivities(query, 0)) {
                String pkg = info.activityInfo.packageName;
                if (activity.getPackageName().equals(pkg) || !info.activityInfo.exported) continue;
                if (!found.containsKey(pkg)) found.put(pkg, new App(info, category));
            }
        }
        Collator collator = Collator.getInstance();
        List<App> sorted = new ArrayList<>(found.values());
        sorted.sort((left, right) -> {
            int byLabel = collator.compare(left.label, right.label);
            return byLabel == 0 ? left.pkg.compareTo(right.pkg) : byLabel;
        });
        installed.clear();
        int previousLowerCount = lowerOrder.size();
        for (App app : sorted) {
            installed.put(app.pkg, app);
            if (!upperOrder.contains(app.pkg) && !lowerOrder.contains(app.pkg)) lowerOrder.add(app.pkg);
        }
        if (lowerOrder.size() != previousLowerCount) save();
        reloadRows();
    }

    private void reloadRows() {
        if (tileWidth == 0) return;
        boolean focusUpper = upper.hasFocus();
        boolean focusLower = lower.hasFocus();
        upper.replace(visible(upperOrder), focusUpper);
        lower.replace(visible(lowerOrder), focusLower);
        if ((focusUpper && upper.apps.isEmpty()) || (focusLower && lower.apps.isEmpty())) focusStart();
        scheduleFocusRecovery();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnGlobalFocusChangeListener(watchFocus);
        scheduleFocusRecovery();
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnGlobalFocusChangeListener(watchFocus);
        removeCallbacks(recoverFocus);
        super.onDetachedFromWindow();
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) scheduleFocusRecovery();
    }

    private void scheduleFocusRecovery() {
        removeCallbacks(recoverFocus);
        post(recoverFocus);
    }

    private boolean isHomeControl(View view) {
        return view != null && view.isShown() && (view == arrange || view == inputs || view == settings
                || view.getParent() == upper || view.getParent() == lower);
    }

    void ensureVisibleFocus() {
        if (!hasWindowFocus() || !isShown() || isHomeControl(findFocus())) return;
        if (isHomeControl(lastHomeFocus) && lastHomeFocus.requestFocus()) return;
        focusStart();
    }

    private List<String> visible(List<String> order) {
        List<String> visible = new ArrayList<>();
        for (String pkg : order) {
            if (!hidden.contains(pkg) && installed.containsKey(pkg)) visible.add(pkg);
        }
        return visible;
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width <= 0 || height <= 0) return;
        post(() -> {
            tileWidth = Math.max(1, Math.min(dp(133), (getWidth() - dp(144)) / 6));
            tileHeight = Math.max(1, Math.min(tileWidth * 9 / 16, getHeight() / 6));
            reloadRows();
            focusStart();
        });
    }

    void focusStart() {
        if (!upper.apps.isEmpty()) upper.selectStart();
        else if (!lower.apps.isEmpty()) lower.selectStart();
        else arrange.requestFocus();
    }

    private boolean headerKey(View view, int key, KeyEvent event) {
        if (!isDirection(key)) return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (view == settings) inputs.requestFocus();
                else arrange.requestFocus();
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (view == arrange) inputs.requestFocus();
                else settings.requestFocus();
            }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) focusStart();
        }
        return true;
    }

    private void openSettings() {
        if (timers != null) {
            Menu menu = new Menu("設定", "上下選擇，按確認開啟");
            menu.compact = true;
            menu.add("電視設定", () -> {
                menu.close();
                openSystemSettings();
            });
            menu.add("定時與鬧鐘", () -> timers.show(this::openSettings));
            menu.show();
            return;
        }
        openSystemSettings();
    }

    void dismissMenus() {
        if (activeMenu != null) activeMenu.close();
    }


    private void openSystemSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (android.content.ActivityNotFoundException | SecurityException exception) {
            Toast.makeText(activity, "無法開啟電視設定。", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isDirection(int key) {
        return key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams pillParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(42));
        params.leftMargin = dp(12);
        return params;
    }

    private GradientDrawable surface(int color, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(11));
        if (focused) bg.setStroke(dp(2), FOCUS);
        return bg;
    }

    TextView button(String label, Runnable action) {
        TextView button = new TextView(activity);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(15), 0, dp(15), 0);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setOnClickListener(view -> action.run());
        button.setBackground(surface(TILE, false));
        button.setOnFocusChangeListener((view, focused) ->
                view.setBackground(surface(focused ? 0xff4b5868 : TILE, focused)));
        return button;
    }

    private final class App {
        final ResolveInfo info;
        final String label;
        final String pkg;
        final String category;

        App(ResolveInfo info, String category) {
            this.info = info;
            this.category = category;
            pkg = info.activityInfo.packageName;
            label = info.loadLabel(packages).toString();
        }

        Drawable banner() {
            return info.activityInfo.loadBanner(packages);
        }

        void open() {
            Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(category)
                    .setComponent(new ComponentName(pkg, info.activityInfo.name))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            try {
                activity.startActivity(launch);
            } catch (android.content.ActivityNotFoundException | SecurityException exception) {
                Toast.makeText(activity, "無法開啟 " + label, Toast.LENGTH_SHORT).show();
                refreshApps();
            }
        }
    }

    private final class Row extends LinearLayout {
        final boolean large;
        List<String> apps = new ArrayList<>();
        int start;
        int selected;

        Row(boolean large) {
            super(activity);
            this.large = large;
            setGravity(large ? Gravity.CENTER : Gravity.START | Gravity.CENTER_VERTICAL);
            setClipToPadding(false);
            setClipChildren(false);
            setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            setPadding(dp(24), dp(14), dp(24), dp(14));
        }

        int capacity() {
            if (large) return 3;
            return Math.max(1, (TwoRowHome.this.getWidth() - dp(48)) / (tileWidth + dp(16)));
        }

        void replace(List<String> updated, boolean focus) {
            String prior = apps.isEmpty() ? null : apps.get(selected);
            boolean unchanged = apps.equals(updated) && getChildCount() == Math.min(capacity(), updated.size());
            if (unchanged && getChildCount() > 0) {
                unchanged = getChildAt(0).getLayoutParams().width == tileWidth * (large ? 2 : 1);
            }
            if (unchanged) return;
            apps = updated;
            selected = Math.max(0, apps.indexOf(prior));
            start = 0;
            if (selected >= capacity()) start = selected - capacity() + 1;
            render(focus, 0);
        }

        void selectStart() {
            if (apps.isEmpty()) return;
            if (start == 0) {
                selected = 0;
                getChildAt(0).requestFocus();
            } else {
                start = 0;
                selected = 0;
                render(true, 0);
            }
        }

        void focusNear(int slot) {
            if (apps.isEmpty()) return;
            getChildAt(Math.max(0, Math.min(slot, getChildCount() - 1))).requestFocus();
        }

        private int labelHeight() {
            return dp(large ? 32 : 26);
        }

        private void render(boolean focus, int direction) {
            Set<String> previous = new LinkedHashSet<>();
            for (int i = 0; i < getChildCount(); i++) previous.add((String) getChildAt(i).getTag());
            int factor = large ? 2 : 1;
            int gap = dp(large ? 30 : 16);
            int count = Math.min(apps.size(), capacity());
            while (getChildCount() > count) removeViewAt(getChildCount() - 1);
            View chosen = null;
            for (int slot = 0; slot < count; slot++) {
                int index = (start + slot) % apps.size();
                App app = installed.get(apps.get(index));
                FrameLayout tile = (FrameLayout) getChildAt(slot);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        tileWidth * factor, tileHeight * factor + labelHeight());
                params.setMargins(gap / 2, 0, gap / 2, 0);
                if (tile == null) {
                    tile = new FrameLayout(activity);
                    addView(tile, params);
                } else if (tile.getLayoutParams().width != params.width || tile.getLayoutParams().height != params.height) {
                    tile.setLayoutParams(params);
                }
                bindTile(tile, app, index);
                if (direction != 0) {
                    tile.setTranslationX(direction * dp(12));
                    if (!previous.contains(app.pkg)) tile.setAlpha(0.4f);
                    tile.animate().translationX(0).alpha(1).setDuration(155).start();
                }
                if (index == selected) chosen = tile;
            }
            if (focus && chosen != null) chosen.requestFocus();
        }

        private void bindTile(FrameLayout tile, App app, int index) {
            tile.removeAllViews();
            tile.setTag(app.pkg);
            tile.setContentDescription(app.label);
            tile.setFocusable(true);
            tile.setFocusableInTouchMode(true);
            int artHeight = tileHeight * (large ? 2 : 1);
            FrameLayout card = new FrameLayout(activity);
            card.setBackground(surface(TILE, tile.isFocused()));
            int inset = dp(large ? 9 : 5);
            card.setPadding(inset, inset, inset, inset);
            Drawable banner = app.banner();
            ImageView art = new ImageView(activity);
            art.setImageDrawable(banner == null ? app.info.loadIcon(packages) : banner);
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            card.addView(art, new FrameLayout.LayoutParams(-1, -1));
            tile.addView(card, new FrameLayout.LayoutParams(-1, artHeight));

            TextView name = new TextView(activity);
            name.setText(app.label);
            name.setGravity(Gravity.CENTER);
            name.setPadding(dp(3), dp(3), dp(3), 0);
            name.setTextColor(Color.WHITE);
            name.setTextSize(large ? 18 : 14);
            name.setSingleLine();
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            name.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
            name.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams label = new FrameLayout.LayoutParams(-1, labelHeight());
            label.topMargin = artHeight;
            tile.addView(name, label);
            tile.setOnClickListener(view -> app.open());
            tile.setOnFocusChangeListener((view, focused) -> {
                if (focused) selected = index;
                card.setBackground(surface(TILE, focused));
                view.setTranslationZ(focused ? dp(2) : 0);
                float scale = focused ? 1.065f : 1f;
                view.animate().scaleX(scale).scaleY(scale).setDuration(135).start();
            });
            tile.setOnKeyListener((view, key, event) -> {
                if (!isDirection(key)) return false;
                if (event.getAction() == KeyEvent.ACTION_DOWN) handleDirection(key, index, indexOfChild(tile));
                return true;
            });
        }

        private void handleDirection(int key, int index, int slot) {
            if (key == KeyEvent.KEYCODE_DPAD_UP) {
                if (large || upper.apps.isEmpty()) arrange.requestFocus();
                else upper.focusNear(slot * upper.getChildCount() / Math.max(1, getChildCount()));
            } else if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (!large) selectStart();
                else if (!lower.apps.isEmpty()) lower.focusNear(slot * lower.getChildCount() / Math.max(1, getChildCount()));
            } else {
                int direction = key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1;
                selected = Math.floorMod(index + direction, apps.size());
                if (apps.size() <= capacity()) {
                    getChildAt(selected).requestFocus();
                } else if (slot + direction >= 0 && slot + direction < getChildCount()) {
                    getChildAt(slot + direction).requestFocus();
                } else {
                    start = Math.floorMod(start + direction, apps.size());
                    render(true, direction);
                }
            }
        }
    }

    private void showEditor(String focusPackage) {
        Menu menu = new Menu("編排", "上下鍵選擇，按確認編輯。返回可離開。");
        menu.add("新增已安裝 App", () -> {
            menu.close();
            showPicker();
        });
        menu.add("隱藏按鈕", () -> {
            menu.close();
            showVisibility(true);
        });
        menu.add("恢復顯示", () -> {
            menu.close();
            showVisibility(false);
        });
        addEditorRow(menu, upperOrder, "上排", focusPackage);
        addEditorRow(menu, lowerOrder, "下排", focusPackage);
        menu.show();
    }

    private void addEditorRow(Menu menu, List<String> order, String title, String focusPackage) {
        menu.label(title);
        List<String> visible = visible(order);
        for (int position = 0; position < visible.size(); position++) {
            String pkg = visible.get(position);
            TextView item = menu.add((position + 1) + "  " + installed.get(pkg).label, () -> {
                menu.close();
                showActions(pkg, order);
            });
            if (pkg.equals(focusPackage)) menu.initialFocus = item;
        }
        if (visible.isEmpty()) menu.label("目前沒有顯示的 App");
    }

    private void showActions(String pkg, List<String> order) {
        Menu menu = new Menu(installed.get(pkg).label, "選擇位置，按確認立即儲存。");
        List<String> visible = visible(order);
        int position = visible.indexOf(pkg);
        boolean fromUpper = order == upperOrder;
        if (!fromUpper && position > 0) {
            String first = visible.get(0);
            menu.add("移到下排第一個", () -> {
                order.remove(pkg);
                order.add(order.indexOf(first), pkg);
                finishMove(menu, pkg);
            });
        }
        if (position > 0) addMove(menu, "往前移一格", pkg, order, visible.get(position - 1));
        if (position + 1 < visible.size()) addMove(menu, "往後移一格", pkg, order, visible.get(position + 1));
        menu.add(fromUpper ? "移到下排最後" : "移到上排最後", () -> {
            assign(pkg, !fromUpper);
            menu.close();
            showEditor(pkg);
        });
        menu.cancelTo = () -> showEditor(pkg);
        menu.show();
    }

    private void addMove(Menu menu, String label, String pkg, List<String> order, String neighbor) {
        menu.add(label, () -> {
            java.util.Collections.swap(order, order.indexOf(pkg), order.indexOf(neighbor));
            finishMove(menu, pkg);
        });
    }

    private void finishMove(Menu menu, String pkg) {
        save();
        reloadRows();
        menu.close();
        showEditor(pkg);
    }

    private void assign(String pkg, boolean toUpper) {
        List<String> target = toUpper ? upperOrder : lowerOrder;
        List<String> other = toUpper ? lowerOrder : upperOrder;
        other.remove(pkg);
        if (!target.contains(pkg)) target.add(pkg);
        hidden.remove(pkg);
        save();
        reloadRows();
    }

    private void showPicker() {
        Menu menu = new Menu("新增已安裝 App", "選擇 App 後，可指定上排或下排。");
        for (App app : installed.values()) {
            String status = hidden.contains(app.pkg) ? "已隱藏" : upperOrder.contains(app.pkg) ? "上排" : "下排";
            menu.add(app.label + "  ·  " + status, () -> {
                menu.close();
                Menu destination = new Menu(app.label, "選擇要顯示的位置。");
                for (boolean top : new boolean[]{true, false}) {
                    destination.add(top ? "顯示於上排" : "顯示於下排", () -> {
                        assign(app.pkg, top);
                        destination.close();
                        showEditor(app.pkg);
                    });
                }
                destination.cancelTo = this::showPicker;
                destination.show();
            });
        }
        menu.cancelTo = () -> showEditor(null);
        menu.show();
    }

    private void showVisibility(boolean hide) {
        Menu menu = new Menu(hide ? "隱藏按鈕" : "恢復顯示",
                "按確認切換勾選，可多選。右鍵跳到下方「確認」，返回可取消。");
        Set<String> selected = new LinkedHashSet<>();
        for (App app : installed.values()) {
            if (hidden.contains(app.pkg) == hide) continue;
            TextView item = menu.add("□  " + app.label, () -> {});
            item.setOnClickListener(view -> {
                if (!selected.remove(app.pkg)) selected.add(app.pkg);
                item.setText((selected.contains(app.pkg) ? "☑  " : "□  ") + app.label);
            });
        }
        if (menu.items.getChildCount() == 0) menu.label("目前沒有可選擇的 App");
        menu.footer("確認", () -> {
            if (hide) hidden.addAll(selected);
            else hidden.removeAll(selected);
            save();
            reloadRows();
            menu.close();
            showEditor(null);
        });
        menu.cancelTo = () -> showEditor(null);
        menu.show();
    }

    final class Menu {
        final Dialog dialog = new Dialog(activity);
        final LinearLayout panel = new LinearLayout(activity);
        final LinearLayout items = new LinearLayout(activity);
        View initialFocus;
        Runnable cancelTo;
        boolean compact;
        int preferredHeight;
        boolean navigateLeft;

        Menu(String title, String instructions) {
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(20), dp(14), dp(20), dp(14));
            panel.setBackground(surface(BACKGROUND, true));
            TextView headline = text(title, 22);
            headline.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            panel.addView(headline);
            panel.addView(text(instructions, 14));
            ScrollView scroll = new ScrollView(activity);
            scroll.setFillViewport(false);
            items.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(items, new ScrollView.LayoutParams(-1, -2));
            panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            dialog.setContentView(panel);
            dialog.setOnKeyListener((ignored, key, event) -> {
                if (key != KeyEvent.KEYCODE_BACK
                        && (!compact || navigateLeft || key != KeyEvent.KEYCODE_DPAD_LEFT)) {
                    return false;
                }
                if (event.getAction() == KeyEvent.ACTION_UP) goBack();
                return true;
            });
            dialog.setOnCancelListener(ignored -> goBack());
            dialog.setOnDismissListener(ignored -> {
                if (activeMenu == this) activeMenu = null;
            });
        }

        private void goBack() {
            if (activeMenu != this) return;
            close();
            if (cancelTo != null) cancelTo.run();
        }

        private TextView text(String value, int size) {
            TextView view = new TextView(activity);
            view.setText(value);
            view.setTextColor(Color.WHITE);
            view.setTextSize(size);
            view.setPadding(dp(6), dp(5), dp(6), dp(5));
            return view;
        }

        void label(String value) {
            items.addView(text(value, 14));
        }

        TextView add(String label, Runnable action) {
            TextView item = button(label, action);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(42));
            params.topMargin = dp(4);
            items.addView(item, params);
            if (initialFocus == null) initialFocus = item;
            return item;
        }

        void footer(String label, Runnable action) {
            TextView item = button(label, action);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(44));
            params.topMargin = dp(8);
            panel.addView(item, params);
            if (initialFocus == null) initialFocus = item;
            for (int i = 0; i < items.getChildCount(); i++) {
                View choice = items.getChildAt(i);
                if (!choice.isFocusable()) continue;
                choice.setOnKeyListener((view, key, event) -> {
                    if (key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
                    if (event.getAction() == KeyEvent.ACTION_DOWN) item.requestFocus();
                    return true;
                });
            }
        }

        void show() {
            dismissMenus();
            activeMenu = this;
            dialog.show();
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawableResource(android.R.color.transparent);
                int height = preferredHeight > 0 ? preferredHeight
                        : compact ? Math.min(440, 122 + 46 * items.getChildCount()) : 440;
                window.setLayout(Math.min(dp(compact ? 480 : 570), getWidth() - dp(44)),
                        Math.min(dp(height), getHeight() - dp(30)));
            }
            if (initialFocus != null) initialFocus.requestFocus();
        }

        void close() {
            if (activeMenu == this) activeMenu = null;
            dialog.dismiss();
        }
    }
}
