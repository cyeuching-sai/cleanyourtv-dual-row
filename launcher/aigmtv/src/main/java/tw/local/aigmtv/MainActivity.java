package tw.local.aigmtv;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebChromeClient;
import android.webkit.WebBackForwardList;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.Objects;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String HOME = "https://aigm.tv/";
    private static final Set<String> PLAYER_ORIGINS = Set.of(
            "https://v.attzy.com", "https://play.aigm.tv", "https://player.aigm.tv");
    private static final String PLAYER_REMOTE = """
            window.addEventListener('message', event => {
                const allowed = ['https://aigm.tv','https://www.aigm.tv','https://v.attzy.com',
                    'https://play.aigm.tv','https://player.aigm.tv'];
                const data = event.data;
                if (event.source !== parent || !allowed.includes(event.origin)
                        || data?.source !== 'local-tv-remote') return;
                try {
                    if (frameElement && !frameElement.getBoundingClientRect().width) return;
                } catch (_) {}
                const media = document.querySelector('video');
                if (!media || !Number.isFinite(media.duration) || media.duration <= 0) return;
                const report = (failed = false) => parent.postMessage({
                    source:'local-tv-remote-result', command:data.command,
                    seconds:Math.floor(media.currentTime), paused:media.paused, failed
                }, event.origin);
                if (data.command === 'toggle') {
                    if (media.paused) {
                        media.play().then(() => report(), () => report(true));
                        return;
                    }
                    media.pause();
                } else if (['left','right'].includes(data.command)) {
                    const step = data.command === 'left' ? -10 : 10;
                    if (!media.seekable.length) return;
                    const start = media.seekable.start(0);
                    const end = media.seekable.end(media.seekable.length - 1);
                    media.currentTime = Math.max(start, Math.min(end, media.currentTime + step));
                } else {
                    return;
                }
                report();
            });
            """;
    private static final String TV_LAYOUT = """
            (() => {
                if (window.top !== window) return;
                if (window.tvApplyLayout) {
                    window.tvApplyLayout();
                    return;
                }
                const style = document.createElement('style');
                style.id = 'local-tv-layout';
                style.textContent = `
                    @media (orientation: landscape) and (min-width: 720px) {
                        html:has(link[href*="/aigm_m/css/m.css"]) {
                            background: var(--bg, #101012);
                            & :is(body, .fx, .msheet, .mpop, .mso, .mbs) { max-width: none; }
                            & .mgrid3 {
                                grid-template-columns: repeat(auto-fill, minmax(1.1rem, 1fr));
                                gap: .16rem;
                            }
                            & .mgrid3 > * { min-width: 0; }
                            & .mplay .mplayer {
                                position: relative;
                                top: auto;
                                width: min(100%, calc((100vh - 1.28rem) * 16 / 9));
                                margin-inline: auto;
                            }
                            & .mbar { position: relative; top: auto; }
                        }
                    }
                    .mcap { display: none !important; }
                    .local-tv-focus { outline: 3px solid #8bdcff !important;
                        outline-offset: 2px !important; border-radius: 5px; }
                    .local-tv-controls { display: flex; gap: 12px; padding: 8px 18px;
                        align-items: center; justify-content: center; }
                    .local-tv-title { margin-right: auto; min-width: 0; overflow: hidden;
                        text-overflow: ellipsis; white-space: nowrap; color: #e5eef9; }
                    .local-tv-controls button { padding: 6px 14px; border-radius: 6px;
                        background: #252c36; flex: none; }
                    .local-tv-controls button[hidden], .mctl .local-tv-episode-source { display: none !important; }
                    .mmenu.is-open :is(a, button) { min-height: 36px; }
                    .mmenu { right: 0 !important; width: min(44vw, 3.2rem) !important;
                        transition: none !important; }
                    .mmenu-mask { transition: none !important; }
                    html:has(link[href*="/aigm_m/css/m.css"]) body.local-tv-theater .mplayer {
                        position: fixed; inset: 0; margin: auto; width: 100vw;
                        height: 100vh; max-width: none; z-index: 9999;
                    }
                `;
                const episodeControl = step => {
                    const label = step === 'prev' ? '上一集' : '下一集';
                    return [...document.querySelectorAll('.mctl [data-step], .mctl button, .mctl a')]
                        .find(el => el.dataset.step === step ||
                            (step === 'prev' && el.dataset.step === 'previous') ||
                            el.textContent.trim() === label);
                };
                window.tvSelectEpisode = step => {
                    const source = episodeControl(step);
                    if (!source || source.matches(':disabled,[aria-disabled="true"]')) return false;
                    source.click();
                    return true;
                };
                const syncEpisodeControls = controls => {
                    for (const step of ['prev', 'next']) {
                        const source = episodeControl(step);
                        controls.querySelector('[data-tv-action="' + step + '"]').hidden =
                            !source || source.matches(':disabled,[aria-disabled="true"]');
                        source?.classList.add('local-tv-episode-source');
                    }
                };
                window.tvApplyLayout = () => {
                    if (!style.isConnected && document.documentElement) {
                        (document.head || document.documentElement).append(style);
                        performance.mark('local-tv-layout');
                    }
                    const player = document.querySelector('.mplayer');
                    if (!player) return;
                    for (const control of document.querySelectorAll('.mctl button, .mctl a, .mbar button, .mbar a')) {
                        const labels = {'换线路':'換線路', '线路':'線路',
                            '选择线路':'選擇線路', '选集':'選集', '全屏':'全螢幕'};
                        const walker = document.createTreeWalker(control, NodeFilter.SHOW_TEXT);
                        while (walker.nextNode()) {
                            const node = walker.currentNode;
                            const label = labels[node.data.trim()];
                            if (label && label !== node.data.trim()) node.data = label;
                        }
                    }
                    const watch = document.querySelector('.watch-title');
                    const title = watch?.querySelector('h1')?.textContent.trim();
                    const episode = watch?.querySelector('span')?.textContent.trim();
                    const caption = [title, episode].filter(Boolean).join(' · ');
                    const existing = player.previousElementSibling;
                    if (existing?.classList.contains('local-tv-controls')) {
                        const label = existing.querySelector('.local-tv-title');
                        if (label.textContent !== caption) label.textContent = caption;
                        syncEpisodeControls(existing);
                        return;
                    }
                    const controls = document.createElement('div');
                    controls.className = 'local-tv-controls';
                    const titleLabel = document.createElement('span');
                    titleLabel.className = 'local-tv-title';
                    titleLabel.textContent = caption;
                    controls.append(titleLabel);
                    for (const [action,label] of [['play','播放／暫停'],
                                                   ['prev','上一集'],['next','下一集'],['theater','滿版畫面']]) {
                        const button = document.createElement('button');
                        button.textContent = label;
                        button.dataset.tvAction = action;
                        if (action === 'prev' || action === 'next') {
                            button.addEventListener('click', () => window.tvSelectEpisode(action));
                        }

                        controls.append(button);
                    }
                    syncEpisodeControls(controls);
                    player.before(controls);
                    performance.mark('local-tv-controls');
                };
                window.tvApplyLayout();
                if (document.readyState === 'loading') {
                    const observer = new MutationObserver(window.tvApplyLayout);
                    observer.observe(document, {childList:true, subtree:true});
                    document.addEventListener('DOMContentLoaded', () => {
                        observer.disconnect();
                        window.tvApplyLayout();
                    }, {once:true});
                }
            })();
            """;
    private static final String TV_NAVIGATION = """
            (() => {
                if (window.tvNavigate) return !!document.querySelector('.mplayer, .player-frame');
                const selector = 'a[href],button,input:not([type=hidden]),select,textarea,[role=button]';
                const center = r => [(r.left + r.right) / 2, (r.top + r.bottom) / 2];
                const usable = el => {
                    const r = el.getBoundingClientRect();
                    const style = getComputedStyle(el);
                    return r.width >= 12 && r.height >= 12 && !el.disabled
                        && style.visibility !== 'hidden' && style.display !== 'none'
                        && !el.closest('[hidden], [inert], [aria-hidden=true]');
                };
                const onScreen = el => {
                    const [x,y] = center(el.getBoundingClientRect());
                    const hit = document.elementFromPoint(x,y);
                    return hit && (hit === el || el.contains(hit));
                };
                const isCard = el => el.getBoundingClientRect().height > 70
                    && !!el.querySelector('img');
                let current;
                let beforeMenu;
                let continueCard;
                let activeMenu;
                const player = document.querySelector('.mplayer');
                const playbackRows = ['.local-tv-controls', '.mctl', '.mbar', '.minfo,.mdesc', '.meps'];
                const rowFocus = new Map();
                const visiblePanel = () => document.querySelector(
                    '.mmenu.is-open,.mbs.is-open,.msheet.is-open,.mpop.is-open,.mso.is-open');

                const moveInPlayback = (items, key) => {
                    const rows = playbackRows.map(group => items.filter(el => el.closest(group)));
                    const index = rows.findIndex(row => row.includes(current));
                    if (index < 0) return rows[0][0];
                    rowFocus.set(index, current);
                    if (key === 21 || key === 22) {
                        const row = rows[index];
                        const next = row.indexOf(current) + (key === 21 ? -1 : 1);
                        return row[next] || current;
                    }
                    const step = key === 19 ? -1 : 1;
                    for (let next = index + step; next >= 0 && next < rows.length; next += step) {
                        const row = rows[next];
                        if (row.length) {
                            const remembered = rowFocus.get(next);
                            return row.includes(remembered) ? remembered : row[0];
                        }
                    }
                    return current;
                };

                const focusKey = 'local-tv-focus:' + location.pathname + location.search;
                const cardLink = el => el.matches('a[href]') ? el.href : null;
                let restoreFocus = !player;
                const rememberCard = () => {
                    if (player || !current || !isCard(current) || !cardLink(current)) return;
                    const rect = current.getBoundingClientRect();
                    try {
                        sessionStorage.setItem(focusKey, JSON.stringify({
                            href: cardLink(current), scroll: scrollY, x: rect.left, y: rect.top,
                            continued: !!current.closest('[data-cw-list]')
                        }));
                    } catch (_) {}
                };
                const restoreCard = items => {
                    try {
                        const saved = JSON.parse(sessionStorage.getItem(focusKey));
                        if (!saved) return null;
                        const cards = items.filter(el => isCard(el) && cardLink(el));
                        const exact = cards.filter(el => cardLink(el) === saved.href);
                        const group = cards.filter(el =>
                            !!el.closest('[data-cw-list]') === saved.continued);
                        const sameGroup = exact.filter(el => group.includes(el));
                        const candidates = sameGroup.length ? sameGroup : exact.length ? exact : group;
                        if (!candidates.length) return null;
                        scrollTo({top:saved.scroll, behavior:'instant'});
                        const distance = el => {
                            const rect = el.getBoundingClientRect();
                            return Math.abs(rect.top - saved.y) * 3 + Math.abs(rect.left - saved.x);
                        };
                        const restored = candidates.reduce((best, el) => distance(el) < distance(best) ? el : best);
                        scrollBy({top:restored.getBoundingClientRect().top - saved.y, behavior:'instant'});
                        return restored;
                    } catch (_) {
                        return null;
                    }
                };
                window.addEventListener('pagehide', rememberCard);
                document.addEventListener('click', rememberCard, true);
                window.addEventListener('pageshow', event => {
                    if (event.persisted && !player) {
                        restoreFocus = true;
                        window.tvNavigate(0);
                    }
                });
                window.tvNavigate = key => {
                    const panel = visiblePanel();
                    const items = Array.from((panel || document).querySelectorAll(selector)).filter(usable);
                    const deterministic = !!player && !panel;
                    const homeTab = !panel && !player ? items.find(el => el.matches('[data-tab-home]')) : null;
                    if (panel !== activeMenu) {
                        current?.classList.remove('local-tv-focus');
                        if (panel) {
                            beforeMenu = current;
                            current = items.find(el => el.closest('.mmenu__chs')) || items[0];
                        } else {
                            current = beforeMenu;
                        }
                        activeMenu = panel;
                        key = 0;
                    }
                    if (restoreFocus && !panel && items.length) {
                        restoreFocus = false;
                        const restored = restoreCard(items);
                        if (restored) {
                            current?.classList.remove('local-tv-focus');
                            current = restored;
                            if (!onScreen(current)) {
                                current.scrollIntoView({block:'center', inline:'nearest', behavior:'instant'});
                            }
                        }
                    }
                    if (homeTab && key === 19 && current?.closest('[data-cw-list]')) {
                        continueCard = current;
                        current.classList.remove('local-tv-focus');
                        current = homeTab;
                        scrollTo(0, 0);
                    } else if (homeTab && key === 20 && current === homeTab
                            && continueCard && items.includes(continueCard)) {
                        current.classList.remove('local-tv-focus');
                        current = continueCard;
                    } else if (!current || !items.includes(current) || (!deterministic && !onScreen(current))) {
                        current?.classList.remove('local-tv-focus');
                        const visible = items.filter(onScreen);
                        current = items.find(el => el.dataset.tvAction === 'play')
                            || visible.find(isCard)
                            || visible[0];
                    } else if (key !== 0 && deterministic) {
                        const next = moveInPlayback(items, key);
                        if (next && next !== current) {
                            current.classList.remove('local-tv-focus');
                            current = next;
                        }
                    } else if (key !== 0) {
                        const rect = current.getBoundingClientRect();
                        const [x,y] = center(rect);
                        const horizontal = key === 21 || key === 22;
                        const direction = key === 19 || key === 21 ? -1 : 1;
                        const candidates = [];
                        for (const el of items) {
                            if (el === current) continue;
                            const next = el.getBoundingClientRect();
                            const [cx,cy] = center(next);
                            const main = direction * (horizontal ? cx-x : cy-y);
                            const cross = Math.abs(horizontal ? cy-y : cx-x);
                            if (main < 8 || (horizontal && cross > 48)) continue;
                            const overlap = Math.min(rect.bottom,next.bottom) - Math.max(rect.top,next.top);
                            if (key === 19 && overlap > Math.min(rect.height,next.height) * .4) continue;
                            const gap = horizontal ? main
                                : Math.max(0, direction < 0 ? rect.top-next.bottom : next.top-rect.bottom);
                            candidates.push({el,gap,cross,main,visible:onScreen(el)});
                        }
                        const sameKind = candidates.filter(item => horizontal
                            ? current.dataset.tvAction && item.el.dataset.tvAction
                            : isCard(current) && isCard(item.el));
                        const choices = sameKind.length ? sameKind : candidates;
                        const first = Math.min(...choices.map(item => item.gap));
                        const nearest = key === 20
                            ? candidates.sort((a,b) => (a.main + a.cross * 3 + (a.visible ? 0 : 45))
                                - (b.main + b.cross * 3 + (b.visible ? 0 : 45)))[0]?.el
                            : choices.filter(item => item.gap <= first + (horizontal ? 12 : 26))
                                .sort((a,b) => a.cross-b.cross || a.main-b.main)[0]?.el;
                        if (nearest) {
                            current.classList.remove('local-tv-focus');
                            current = nearest;
                        } else if (!horizontal) {
                            scrollBy(0, direction * innerHeight * .55);
                        }
                    }
                    if (!current) return null;
                    const bounds = current.getBoundingClientRect();
                    if (!onScreen(current) || (key !== 0 && isCard(current)
                            && (bounds.top < 45 || bounds.bottom > innerHeight - 24))) {
                        if (current.dataset.tvAction) scrollTo(0,0);
                        else current.scrollIntoView({block:deterministic ? 'nearest' : 'center',
                            inline:'nearest', behavior:'instant'});
                    }
                    current.classList.add('local-tv-focus');
                    const action = current.dataset.tvAction;
                    if (['theater','next','prev'].includes(action)) return action;
                    if (action === 'play' && player) {
                        const [x,y] = center(player.getBoundingClientRect());
                        return [x / innerWidth, y / innerHeight, 'play'];
                    }
                    const [x,y] = center(current.getBoundingClientRect());
                    return onScreen(current) ? [x / innerWidth, y / innerHeight] : null;
                };
                window.tvClearFocus = () => current?.classList.remove('local-tv-focus');

                const origins = ['https://v.attzy.com','https://play.aigm.tv','https://player.aigm.tv'];
                let feedbackTimer;
                window.tvMediaCommand = command => {
                    const frame = player?.querySelector('iframe');
                    if (!frame) return false;
                    const origin = new URL(frame.src, location.href).origin;
                    if (!origins.includes(origin)) return false;
                    frame.contentWindow.postMessage({source:'local-tv-remote', command}, origin);
                    return true;
                };
                window.addEventListener('message', event => {
                    const frame = player?.querySelector('iframe');
                    const data = event.data;
                    if (!frame || event.source !== frame.contentWindow || !origins.includes(event.origin)
                        || data?.source !== 'local-tv-remote-result'
                        || !Number.isFinite(data.seconds)) return;
                    let status = document.getElementById('local-tv-media-status');
                    if (!status) {
                        status = document.createElement('div');
                        status.id = 'local-tv-media-status';
                        status.style.cssText = 'position:fixed;top:16px;left:50%;transform:translateX(-50%);'
                            + 'border-radius:8px;background:#202735;color:white;padding:10px 18px;z-index:10000';
                        document.body.append(status);
                    }
                    const minutes = Math.floor(data.seconds / 60);
                    const seconds = String(data.seconds % 60).padStart(2,'0');
                    const action = data.failed ? '無法播放' : data.command === 'left' ? '快退'
                        : data.command === 'right' ? '快轉' : data.paused ? '已暫停' : '播放';
                    status.textContent = action + '  ' + minutes + ':' + seconds;
                    status.hidden = false;
                    clearTimeout(feedbackTimer);
                    feedbackTimer = setTimeout(() => status.hidden = true, 1400);
                });
                window.tvCloseMenu = () => {
                    const close = document.querySelector('.mmenu.is-open [data-mmenu-close]');
                    if (!close) return false;
                    close.click();
                    window.tvNavigate(0);
                    return true;
                };
                const observePanel = new MutationObserver(() => {
                    if (visiblePanel() !== activeMenu) window.tvNavigate(0);
                });
                document.querySelectorAll('.mmenu,.mbs,.msheet,.mpop,.mso').forEach(panel =>
                    observePanel.observe(panel, {attributes:true,attributeFilter:['class']}));
                return !!document.querySelector('.mplayer, .player-frame');
            })()
            """;
    private FrameLayout root;
    private WebView web;
    private Pointer pointer;
    private View video;
    private WebChromeClient.CustomViewCallback videoCallback;
    private float x;
    private float y;
    private boolean cursorMode;
    private boolean playerKeys;
    private boolean playbackHintShown;
    private boolean returnToPlayerKeys;
    private boolean theater;
    private boolean pageReady;
    private boolean modeChangedByUser;
    private boolean confirmLongPressed;
    private final Runnable hidePointer = () -> pointer.setVisibility(View.INVISIBLE);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(0xff151921);
        web = new WebView(this);
        web.setBackgroundColor(0xff151921);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setUseWideViewPort(true);
        web.getSettings().setLoadWithOverviewMode(true);
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, PLAYER_REMOTE, PLAYER_ORIGINS);
            WebViewCompat.addDocumentStartJavaScript(web, TV_LAYOUT,
                    Set.of("https://aigm.tv", "https://www.aigm.tv"));
        }
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return request.isForMainFrame() && !isSite(request.getUrl());
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                pageReady = false;
                modeChangedByUser = false;
                theater = false;
                playerKeys = false;
                returnToPlayerKeys = false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!isSite(Uri.parse(url))) return;
                view.evaluateJavascript(TV_LAYOUT, null);
                view.evaluateJavascript("""
                        JSON.stringify({
                            layout: performance.getEntriesByName('local-tv-layout')[0]?.startTime,
                            controls: performance.getEntriesByName('local-tv-controls')[0]?.startTime,
                            paint: performance.getEntriesByName('first-paint')[0]?.startTime,
                            width: document.body?.getBoundingClientRect().width
                        })
                        """, timings -> android.util.Log.d("AiGmPaint", timings));
                view.evaluateJavascript(TV_NAVIGATION, player -> {
                    pageReady = true;
                    if (!modeChangedByUser) {
                        boolean playback = "true".equals(player);
                        if (playback) {
                            x = root.getWidth() / 2f;
                            y = root.getHeight() / 2f;
                        }
                        setCursorMode(false);
                    }
                });
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (video != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                video = view;
                videoCallback = callback;
                web.setVisibility(View.INVISIBLE);
                root.addView(video, 1, new FrameLayout.LayoutParams(-1, -1));
                pointer.setVisibility(View.INVISIBLE);
            }

            @Override
            public void onHideCustomView() {
                hideVideo();
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        pointer = new Pointer();
        pointer.setVisibility(View.INVISIBLE);
        root.addView(pointer, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        setImmersive();
        root.post(() -> {
            x = root.getWidth() / 2f;
            y = root.getHeight() / 2f;
            pointer.invalidate();
        });
        if (state == null || web.restoreState(state) == null) web.loadUrl(HOME);
        Toast.makeText(this, "方向鍵選取，確認開啟。長按確認可切換游標。",
                Toast.LENGTH_LONG).show();
    }

    private boolean isSite(Uri uri) {
        return "https".equalsIgnoreCase(uri.getScheme())
                && ("aigm.tv".equalsIgnoreCase(uri.getHost())
                    || "www.aigm.tv".equalsIgnoreCase(uri.getHost()));
    }


    private void setImmersive() {
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard.isAcceptingText() && root.getRootWindowInsets() != null
                && android.os.Build.VERSION.SDK_INT >= 30
                && root.getRootWindowInsets().isVisible(android.view.WindowInsets.Type.ime())) {
            return super.dispatchKeyEvent(event);
        }
        int key = event.getKeyCode();
        boolean confirmKey = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        if (confirmKey && event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0) confirmLongPressed = false;
            if (event.isLongPress()) confirmLongPressed = true;
        }
        if (confirmKey && event.getAction() == KeyEvent.ACTION_UP && event.isCanceled()) return true;
        if (pageReady && key == KeyEvent.KEYCODE_MEDIA_NEXT) {
            if (event.getAction() == KeyEvent.ACTION_UP) nextEpisode();
            return true;
        }
        if (confirmKey && event.getAction() == KeyEvent.ACTION_UP
                && (confirmLongPressed || event.getEventTime() - event.getDownTime() >= 500)
                && video == null && pageReady) {
            modeChangedByUser = true;
            boolean enableCursor = !cursorMode;
            if (enableCursor) returnToPlayerKeys = playerKeys;
            playerKeys = !enableCursor && (theater || returnToPlayerKeys);
            setCursorMode(enableCursor);
            Toast.makeText(this, enableCursor ? "游標操作" : "方向鍵操作",
                    Toast.LENGTH_SHORT).show();
            return true;
        }
        if (!cursorMode && key == KeyEvent.KEYCODE_DPAD_DOWN && (video != null || theater)) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                if (video != null) hideVideo();
                if (theater) leaveTheater();
                else exitPlayerKeys();
            }
            return true;
        }
        if (playerKeys && !cursorMode) {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    sendMediaCommand(key == KeyEvent.KEYCODE_DPAD_LEFT ? "left" : "right");
                }
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
                if (event.getAction() == KeyEvent.ACTION_UP) sendMediaCommand("toggle");
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (!theater && event.getAction() == KeyEvent.ACTION_UP) {
                    exitPlayerKeys();
                }
                return true;
            }
        }
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (useCursor()) move(key, event.getRepeatCount());
                    else navigate(key, false);
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    if (useCursor()) click();
                    else navigate(0, true);
                }
                return true;
            default:
                return super.dispatchKeyEvent(event);
        }
    }

    private void sendMediaCommand(String command) {
        web.evaluateJavascript("window.tvMediaCommand?.('" + command + "')", sent -> {
            if (!"true".equals(sent)) {
                Toast.makeText(this, "這個播放器目前無法用方向鍵調整", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showPlaybackHint() {
        if (playbackHintShown) return;
        playbackHintShown = true;
        Toast.makeText(this, "左右各調整 10 秒，確認鍵播放／暫停，方向鍵向下回到控制列",
                Toast.LENGTH_SHORT).show();
    }

    private void exitPlayerKeys() {
        playerKeys = false;
        setCursorMode(false);
    }

    private void nextEpisode() {
        web.evaluateJavascript("window.tvSelectEpisode?.('next')", result -> {
            if (!"true".equals(result)) Toast.makeText(this, "目前沒有下一集", Toast.LENGTH_SHORT).show();
        });
    }

    private void leaveTheater() {
        theater = false;
        web.evaluateJavascript("document.body.classList.remove('local-tv-theater')", null);
        exitPlayerKeys();
    }

    private boolean useCursor() {
        return cursorMode || video != null || !pageReady;
    }

    private void setCursorMode(boolean enabled) {
        cursorMode = enabled;
        if (enabled) {
            web.evaluateJavascript("window.tvClearFocus?.()", null);
            showPointer();
        } else {
            pointer.setVisibility(View.INVISIBLE);
            navigate(0, false);
        }
    }

    private void navigate(int key, boolean activate) {
        web.evaluateJavascript("window.tvNavigate?.(" + key + ")", value -> {
            if (!activate || useCursor() || value == null || "null".equals(value)) return;
            if ("\"prev\"".equals(value)) {
                web.evaluateJavascript("window.tvSelectEpisode?.('prev')", null);
                return;
            }
            if ("\"next\"".equals(value)) {
                nextEpisode();
                return;
            }
            if ("\"theater\"".equals(value)) {
                theater = true;
                web.evaluateJavascript("document.body.classList.add('local-tv-theater')", null);
                playerKeys = true;
                web.evaluateJavascript("document.querySelector('.mplayer iframe')?.focus()", null);
                showPlaybackHint();
                return;
            }
            try {
                JSONArray point = new JSONArray(value);
                x = (float) (point.getDouble(0) * root.getWidth());
                y = (float) (point.getDouble(1) * root.getHeight());
                click();
                if ("play".equals(point.optString(2))) {
                    playerKeys = true;
                    showPlaybackHint();
                }
            } catch (JSONException exception) {
                android.util.Log.w("AiGmNavigation", "Unexpected navigation coordinates", exception);
            }
        });
    }

    private void move(int key, int repeats) {
        float step = dp(repeats > 4 ? 36 : 18);
        if (key == KeyEvent.KEYCODE_DPAD_LEFT) x -= step;
        if (key == KeyEvent.KEYCODE_DPAD_RIGHT) x += step;
        if (key == KeyEvent.KEYCODE_DPAD_UP) y -= step;
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) y += step;
        if (video == null) {
            if (y < dp(16)) web.scrollBy(0, -(int) step);
            if (y > root.getHeight() - dp(16)) web.scrollBy(0, (int) step);
        }
        x = Math.max(dp(8), Math.min(root.getWidth() - dp(8), x));
        y = Math.max(dp(8), Math.min(root.getHeight() - dp(8), y));
        showPointer();
    }

    private void showPointer() {
        pointer.removeCallbacks(hidePointer);
        pointer.setVisibility(View.VISIBLE);
        pointer.invalidate();
        pointer.postDelayed(hidePointer, 3500);
    }

    private void click() {
        View target = video == null ? web : video;
        long time = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(time, time, MotionEvent.ACTION_UP, x, y, 0);
        target.dispatchTouchEvent(down);
        target.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
        if (video != null) pointer.setVisibility(View.INVISIBLE);
    }

    private void hideVideo() {
        if (video == null) return;
        root.removeView(video);
        video = null;
        WebChromeClient.CustomViewCallback callback = videoCallback;
        videoCallback = null;
        callback.onCustomViewHidden();
        web.setVisibility(View.VISIBLE);
        showPointer();
        setImmersive();
    }

    @Override
    public void onBackPressed() {
        if (video != null) {
            hideVideo();
            return;
        }
        if (theater) {
            leaveTheater();
            return;
        }
        if (cursorMode || playerKeys) {
            exitPlayerKeys();
            return;
        }
        web.evaluateJavascript("window.tvCloseMenu?.()", closed -> {
            if (!"true".equals(closed)) goBack();
        });
    }

    private void goBack() {
        WebBackForwardList history = web.copyBackForwardList();
        int index = history.getCurrentIndex();
        if (index >= 0) {
            String current = history.getItemAtIndex(index).getUrl();
            for (int previous = index - 1; previous >= 0; previous--) {
                if (!Objects.equals(current, history.getItemAtIndex(previous).getUrl())) {
                    web.goBackOrForward(previous - index);
                    return;
                }
            }
        }
        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        web.saveState(state);
    }

    @Override
    protected void onPause() {
        web.onPause();
        web.pauseTimers();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.resumeTimers();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        pointer.removeCallbacks(hidePointer);
        hideVideo();
        root.removeView(web);
        web.destroy();
        super.onDestroy();
    }

    private float dp(int value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private final class Pointer extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Pointer() {
            super(MainActivity.this);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            paint.setColor(Color.BLACK);
            canvas.drawCircle(x, y, dp(7), paint);
            paint.setColor(0xffedfbff);
            canvas.drawCircle(x, y, dp(5), paint);
            paint.setColor(0xff27a4cf);
            canvas.drawCircle(x, y, dp(2), paint);
        }
    }
}
