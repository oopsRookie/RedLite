package app.redlite;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.SafeBrowsingResponse;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.os.Handler;
import android.os.Looper;
import android.webkit.WebResourceResponse;
import android.webkit.URLUtil;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** RedLite 0.4.0: official Xiaohongshu website container with native navigation. */
public final class MainActivity extends Activity {
    static final String PREF = "redlite_settings", BG = "background_enabled", BOOT = "autostart_enabled", LIMIT = "cache_limit_mb";
    private static final String PREFS = "redlite_ui";
    private static final String HOME = "https://www.xiaohongshu.com/explore";
    private static final String LIVE = "https://www.xiaohongshu.com/livelist";
    private static final String MESSAGES = "https://www.xiaohongshu.com/chat";
    private static final int PICK_FILE = 4102;
    private static final String DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
    private WebView webView, popupWebView;
    private ProgressBar progress;
    private ValueCallback<Uri[]> fileCallback;
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private FrameLayout content;
    private TextView settingsFab;
    private boolean hideLive;
    private final Handler playbackHandler = new Handler(Looper.getMainLooper());
    private Runnable playbackStopper;
    private static final String BRIDGE_NAME = "RedLiteBridge";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        hideLive = getPreferences().getBoolean("hide_live", false);
        buildUi();
        configureWebView();
        if (state == null) webView.loadUrl(HOME); else webView.restoreState(state);
    }

    private SharedPreferences getPreferences() { return getSharedPreferences(PREFS, MODE_PRIVATE); }
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        setContentView(root);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(235,55,78)));
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(2)));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        content.addView(webView, new FrameLayout.LayoutParams(-1, -1));

        // Compact draggable settings affordance; no app-owned navigation row.
        settingsFab = new TextView(this);
        settingsFab.setText("⚙");
        settingsFab.setTextSize(19);
        settingsFab.setTextColor(Color.WHITE);
        settingsFab.setGravity(Gravity.CENTER);
        settingsFab.setBackgroundColor(Color.rgb(225, 65, 85));
        settingsFab.setElevation(dp(8));
        settingsFab.setContentDescription("RedLite 设置，长按或拖动可移动");
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        fp.rightMargin = dp(8);
        content.addView(settingsFab, fp);
        settingsFab.setOnClickListener(v -> showSettings());
        settingsFab.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY, startX, startY;
            boolean moved;
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY();
                    startX = p.rightMargin; startY = p.topMargin;
                    moved = false; return true;
                }
                if (e.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    int dx = (int)(e.getRawX() - downX), dy = (int)(e.getRawY() - downY);
                    if (Math.abs(dx) + Math.abs(dy) > dp(5)) moved = true;
                    if (moved) {
                        p.gravity = Gravity.TOP | Gravity.RIGHT;
                        p.rightMargin = Math.max(0, Math.min(content.getWidth() - v.getWidth(), (int)startX - dx));
                        p.topMargin = Math.max(0, Math.min(content.getHeight() - v.getHeight(), (int)startY + dy));
                        v.setLayoutParams(p);
                    }
                    return true;
                }
                if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                    if (!moved) v.performClick();
                    return true;
                }
                return true;
            }
        });
    }

    private void applyTabVisibility() { /* Official website navigation is the only navigation row. */ }

    private void configureWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadsImagesAutomatically(true);
        s.setBlockNetworkImage(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setRenderPriority(WebSettings.RenderPriority.HIGH);
        s.setUserAgentString(DESKTOP_UA);
        webView.addJavascriptInterface(new MediaBridge(), BRIDGE_NAME);
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) { return routeUrl(request.getUrl().toString()); }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return routeUrl(url); }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                progress.setVisibility(View.VISIBLE);
            }
            @Override public void onPageFinished(WebView view, String url) {
                progress.setVisibility(View.GONE);
                CookieManager.getInstance().flush();
                applyResponsivePageFixes();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) Toast.makeText(MainActivity.this, "网页加载失败，请检查网络后重试", Toast.LENGTH_SHORT).show();
            }
            @Override public void onSafeBrowsingHit(WebView view, WebResourceRequest request, int threatType, SafeBrowsingResponse callback) { callback.backToSafety(true); }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value);
                progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try { startActivityForResult(Intent.createChooser(intent, "选择文件"), PICK_FILE); return true; }
                catch (ActivityNotFoundException e) { fileCallback = null; callback.onReceiveValue(null); return true; }
            }
            @Override public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) { callback.onCustomViewHidden(); return; }
                customView = view;
                customViewCallback = callback;
                ((ViewGroup)getWindow().getDecorView()).addView(view, new ViewGroup.LayoutParams(-1, -1));
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                getWindow().getDecorView().setSystemUiVisibility(5894 | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);

            }
            @Override public void onHideCustomView() { hideVideoView(); }
            @Override public boolean onCreateWindow(WebView view, boolean dialog, boolean userGesture, Message resultMsg) {
                if (popupWebView != null) closePopup();
                popupWebView = new WebView(MainActivity.this);
                WebSettings ps = popupWebView.getSettings();
                ps.setJavaScriptEnabled(true);
                ps.setDomStorageEnabled(true);
                ps.setUserAgentString(DESKTOP_UA);
                popupWebView.setWebViewClient(new WebViewClient() {
                    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return handlePopupUrl(r.getUrl()); }
                    @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return handlePopupUrl(Uri.parse(u)); }
                });
                content.addView(popupWebView, new FrameLayout.LayoutParams(1, 1));
                ((WebView.WebViewTransport)resultMsg.obj).setWebView(popupWebView);
                resultMsg.sendToTarget();
                return true;
            }
            @Override public void onCloseWindow(WebView window) { closePopup(); }
        });

        webView.setDownloadListener((url, ua, disposition, mime, length) -> {
            // WebView calls this for actual downloadable responses. Never convert ordinary media navigation into a download.
            if (url == null || url.startsWith("blob:") || url.startsWith("data:")) {
                Toast.makeText(this, "该网页资源暂不支持直接下载", Toast.LENGTH_SHORT).show();
                return;
            }
            String type = mime == null ? "" : mime.toLowerCase(Locale.ROOT);
            if (type.startsWith("video/") || type.startsWith("audio/")) {
                Toast.makeText(this, "媒体由网页播放器处理；如需下载请使用页面提供的下载入口", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                req.setTitle(android.webkit.URLUtil.guessFileName(url, disposition, mime));
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) req.addRequestHeader("Cookie", cookie);
                if (ua != null) req.addRequestHeader("User-Agent", ua);
                req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, android.webkit.URLUtil.guessFileName(url, disposition, mime));
                ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
                Toast.makeText(this, "已加入下载队列", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "下载失败：" + e.getMessage(), Toast.LENGTH_LONG).show(); }
        });
    }

    private boolean handlePopupUrl(Uri uri) {
        if (uri == null) return true;
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if ("http".equals(scheme) || "https".equals(scheme)) {
            if (isXhsHost(uri.getHost())) webView.loadUrl(uri.toString());
            else openExternal(uri);
            closePopup();
        }
        return true;
    }
    private void closePopup() {
        if (popupWebView != null) {
            content.removeView(popupWebView);
            popupWebView.stopLoading();
            popupWebView.destroy();
            popupWebView = null;
        }
    }
    private boolean isXhsHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("xiaohongshu.com") || h.endsWith(".xiaohongshu.com") ||
                h.equals("xhscdn.com") || h.endsWith(".xhscdn.com") ||
                h.equals("xhslink.com") || h.endsWith(".xhslink.com") ||
                h.equals("xhslink.cn") || h.endsWith(".xhslink.cn");
    }
    private boolean routeUrl(String raw) {
        Uri uri;
        try { uri = Uri.parse(raw); } catch (Exception e) { return true; }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if ("http".equals(scheme) || "https".equals(scheme)) {
            if (isXhsHost(uri.getHost())) return false;
            openExternal(uri);
            return true;
        }
        if ("about".equals(scheme) || "blob".equals(scheme) || "data".equals(scheme) || "javascript".equals(scheme)) return false;
        if ("intent".equals(scheme)) {
            try {
                Intent intent = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME);
                Uri fallback = intent.getData();
                if (fallback != null && ("https".equals(fallback.getScheme()) || "http".equals(fallback.getScheme())) && isXhsHost(fallback.getHost())) {
                    webView.loadUrl(fallback.toString());
                } else {
                    String browserFallback = intent.getStringExtra("browser_fallback_url");
                    if (browserFallback != null && isXhsHost(Uri.parse(browserFallback).getHost())) webView.loadUrl(browserFallback);
                    else if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
                }
            } catch (Exception ignored) { }
        }
        return true;
    }
    private void openExternal(Uri uri) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (ActivityNotFoundException ignored) { Toast.makeText(this, "没有可打开此链接的应用", Toast.LENGTH_SHORT).show(); }
    }
    private void openMyProfile() {
        String js = "(function(){try{var s=window.__INITIAL_STATE__||{};var u=s.user||{};var i=u.userInfo||{};var id=i.userId||i.user_id;if(id){location.href='https://www.xiaohongshu.com/user/profile/'+encodeURIComponent(id);return;}var a=[].slice.call(document.querySelectorAll('a[href*=\"/user/profile/\"]'));for(var n=0;n<a.length;n++){var t=(a[n].innerText||'')+(a[n].getAttribute('aria-label')||'');if(t.indexOf('我')>=0||/avatar|user-info/i.test(String(a[n].className))){a[n].click();return;}}location.href='https://www.xiaohongshu.com/explore';}catch(e){}})();";
        webView.evaluateJavascript(js, null);
    }
    private void hideVideoView() {
        if (customView == null) return;
        ((ViewGroup)getWindow().getDecorView()).removeView(customView);
        customView = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        if (customViewCallback != null) { customViewCallback.onCustomViewHidden(); customViewCallback = null; }
    }

    private void applyResponsivePageFixes() {
        String js = "(function(){try{" +
            "if(window.__redliteEnhanceInstalled)return;window.__redliteEnhanceInstalled=true;" +
            "var css='html,body{max-width:100vw!important;overflow-x:hidden!important}*{box-sizing:border-box}'+" +
            " 'img,video,canvas,iframe{max-width:100%!important}'+ " +
            " '.note-container .media-container{max-height:min(133.333vw,82vh)!important;width:100%!important}'+ " +
            " '.note-container .media-container img,.note-container .media-container video{width:auto!important;height:auto!important;max-width:100%!important;max-height:82vh!important;object-fit:contain!important;margin-left:auto!important;margin-right:auto!important}'+ " +
            " 'video{object-fit:contain!important;max-height:82vh!important;background:#000}'+ " +
            " 'video:fullscreen,video:-webkit-full-screen{width:100vw!important;height:100vh!important;max-width:100vw!important;max-height:100vh!important;object-fit:contain!important;margin:auto!important}'+ " +
            " '[role=dialog],[class*=dialog],[class*=Dialog],[class*=modal],[class*=Modal]{max-width:100vw!important;overflow-y:auto!important}';" +
            "var st=document.getElementById('redlite-responsive-fixes');if(!st){st=document.createElement('style');st.id='redlite-responsive-fixes';document.documentElement.appendChild(st);}st.textContent=css;" +
            "function enhance(){document.querySelectorAll('video').forEach(function(v){v.setAttribute('playsinline','');v.playsInline=true;v.muted=false;v.defaultMuted=false;v.style.objectFit='contain';" +
            "if(!v.dataset.redliteBound){v.dataset.redliteBound='1';v.addEventListener('play',function(){if(document.hidden)v.pause();});" +
            "var down=0,origin=0,side=0,timer=null;v.addEventListener('touchstart',function(e){if(!e.touches||!e.touches.length)return;down=Date.now();origin=e.touches[0].clientX;side=origin<innerWidth/2?-1:1;timer=setTimeout(function(){v.currentTime=Math.max(0,v.currentTime+side*10);},450);},{passive:true});" +
            "v.addEventListener('touchend',function(){if(timer)clearTimeout(timer);timer=null;},{passive:true});" +
            "v.addEventListener('dblclick',function(e){var r=v.getBoundingClientRect();v.currentTime=Math.max(0,Math.min(v.duration||1,v.currentTime+(e.clientX<r.left+r.width/2?-10:10)));});" +
            "var wrap=v.parentElement;if(wrap&&!wrap.querySelector('.redlite-video-tools')){var tools=document.createElement('div');tools.className='redlite-video-tools';tools.style.cssText='position:absolute;z-index:99999;right:8px;top:8px;display:flex;gap:6px;align-items:center';" +
            "var rate=document.createElement('button');rate.textContent='1×';rate.style.cssText='background:#222b;color:white;border:0;border-radius:14px;padding:6px 9px';rate.onclick=function(e){e.stopPropagation();var a=[1,1.25,1.5,2,0.75];var i=a.indexOf(v.playbackRate);v.playbackRate=a[(i+1)%a.length];rate.textContent=v.playbackRate+'×';};" +
            "var vol=document.createElement('button');vol.textContent='音量';vol.style.cssText=rate.style.cssText;vol.onclick=function(e){e.stopPropagation();v.muted=false;v.volume=v.volume>=0.99?0.5:Math.min(1,v.volume+0.25);vol.textContent='音量 '+Math.round(v.volume*100)+'%';};" +
            "var dl=document.createElement('button');dl.textContent='下载';dl.style.cssText=rate.style.cssText;dl.onclick=function(e){e.stopPropagation();var s=v.currentSrc||v.src;if(s)window."+BRIDGE_NAME+".download(s,'redlite-video');};tools.append(rate,vol,dl);if(getComputedStyle(wrap).position==='static')wrap.style.position='relative';wrap.appendChild(tools);}}});" +
            "document.querySelectorAll('.note-container img').forEach(function(im){var host=im.parentElement;if(!host||host.querySelector('.redlite-image-download'))return;if(getComputedStyle(host).position==='static')host.style.position='relative';var b=document.createElement('button');b.className='redlite-image-download';b.textContent='下载图片';b.style.cssText='position:absolute;right:8px;bottom:8px;z-index:99999;background:#222b;color:#fff;border:0;border-radius:16px;padding:7px 10px';b.onclick=function(e){e.preventDefault();e.stopPropagation();var s=im.currentSrc||im.src;if(s)window."+BRIDGE_NAME+".download(s,'redlite-image');};host.appendChild(b);});}" +
            "enhance();if(window.__redliteObserver)window.__redliteObserver.disconnect();window.__redliteObserver=new MutationObserver(enhance);window.__redliteObserver.observe(document.documentElement,{childList:true,subtree:true});" +
            "}catch(e){}})();";
        webView.evaluateJavascript(js, null);
    }

    private final class MediaBridge {
        @JavascriptInterface public void download(String rawUrl, String name) {
            runOnUiThread(() -> enqueueMediaDownload(rawUrl, name));
        }
    }

    private void enqueueMediaDownload(String rawUrl, String prefix) {
        try {
            Uri uri = Uri.parse(rawUrl);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || !isXhsHost(uri.getHost()) && (uri.getHost()==null || !uri.getHost().toLowerCase(Locale.ROOT).endsWith("xhscdn.com"))) {
                Toast.makeText(this, "仅支持下载小红书页面提供的媒体资源", Toast.LENGTH_SHORT).show(); return;
            }
            String file = URLUtil.guessFileName(rawUrl, null, null);
            if (file == null || file.trim().isEmpty() || file.equals("downloadfile")) file = prefix + "-" + System.currentTimeMillis();
            DownloadManager.Request req = new DownloadManager.Request(uri);
            req.setTitle(file);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            String cookie = CookieManager.getInstance().getCookie(rawUrl);
            if (cookie != null) req.addRequestHeader("Cookie", cookie);
            req.addRequestHeader("User-Agent", webView.getSettings().getUserAgentString());
            req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, file);
            ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
            Toast.makeText(this, "已加入下载队列", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "下载失败：" + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onPause() {
        super.onPause();
        boolean backgroundAllowed = getPreferences().getBoolean("background_video", false);
        if (!backgroundAllowed && webView != null) webView.evaluateJavascript("(function(){document.querySelectorAll('video').forEach(function(v){v.pause();});})();", null);
        if (playbackStopper != null) playbackHandler.removeCallbacks(playbackStopper);
    }

    @Override protected void onResume() {
        super.onResume();
        int minutes = getPreferences().getInt("playback_timer_minutes", 0);
        if (minutes > 0) {
            if (playbackStopper != null) playbackHandler.removeCallbacks(playbackStopper);
            playbackStopper = () -> { if (webView != null) webView.evaluateJavascript("(function(){document.querySelectorAll('video').forEach(function(v){v.pause();});})();", null); Toast.makeText(this, "已到达定时播放时长，视频已暂停", Toast.LENGTH_SHORT).show(); };
            playbackHandler.postDelayed(playbackStopper, minutes * 60L * 1000L);
        }
    }

    private void showSettings() {
        String[] choices = {
            "允许后台播放：" + (getPreferences().getBoolean("background_video", false) ? "已开启" : "已关闭"),
            "定时播放时长：" + getPreferences().getInt("playback_timer_minutes", 0) + " 分钟",
            "清理网页缓存（保留登录 Cookie）",
            "重新打开首页",
            "关于 RedLite"
        };
        new AlertDialog.Builder(this).setTitle("设置").setItems(choices, (d, which) -> {
            if (which == 0) {
                boolean enabled = !getPreferences().getBoolean("background_video", false);
                getPreferences().edit().putBoolean("background_video", enabled).apply();
                Toast.makeText(this, "后台播放" + (enabled ? "已开启" : "已关闭"), Toast.LENGTH_SHORT).show();
            } else if (which == 1) {
                final String[] labels = {"关闭", "15 分钟", "30 分钟", "60 分钟", "90 分钟"};
                final int[] values = {0, 15, 30, 60, 90};
                new AlertDialog.Builder(this).setTitle("定时播放").setItems(labels, (dialog, index) -> {
                    getPreferences().edit().putInt("playback_timer_minutes", values[index]).apply();
                    if (playbackStopper != null) playbackHandler.removeCallbacks(playbackStopper);
                    if (values[index] > 0) {
                        playbackStopper = () -> {
                            if (webView != null) webView.evaluateJavascript("(function(){document.querySelectorAll('video').forEach(function(v){v.pause();});})();", null);
                            Toast.makeText(this, "已到达定时播放时长，视频已暂停", Toast.LENGTH_SHORT).show();
                        };
                        playbackHandler.postDelayed(playbackStopper, values[index] * 60L * 1000L);
                    }
                }).show();
            } else if (which == 2) {
                webView.clearCache(true);
                Toast.makeText(this, "网页缓存已清理，登录 Cookie 保留", Toast.LENGTH_SHORT).show();
            } else if (which == 3) {
                webView.loadUrl(HOME);
            } else {
                new AlertDialog.Builder(this).setTitle("关于 RedLite")
                    .setMessage("RedLite 0.6.0\\n第三方小红书网页容器；登录与内容由官方网页提供。")
                    .setPositiveButton("知道了", null).show();
            }
        }).setNegativeButton("关闭", null).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount(); result = new Uri[n];
                    for (int i = 0; i < n; i++) result[i] = data.getClipData().getItemAt(i).getUri();
                } else if (data.getData() != null) result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }
    @Override protected void onSaveInstanceState(Bundle out) { if (webView != null) webView.saveState(out); super.onSaveInstanceState(out); }
    @Override public void onBackPressed() {
        if (customView != null) { hideVideoView(); return; }
        if (popupWebView != null) { closePopup(); return; }
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        closePopup();
        if (customView != null) hideVideoView();
        if (webView != null) {
            CookieManager.getInstance().flush();
            webView.stopLoading(); webView.setWebChromeClient(null); webView.setWebViewClient(null); webView.destroy();
        }
        super.onDestroy();
    }
}