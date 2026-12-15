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
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;

/** RedLite 0.4.0: official Xiaohongshu website container with native navigation. */
public final class MainActivity extends Activity {
    static final String PREF = "redlite_settings", BG = "background_enabled", BOOT = "autostart_enabled", LIMIT = "cache_limit_mb";
    private static final String PREFS = "redlite_ui";
    private static final String HOME = "https://www.xiaohongshu.com/explore";
    private static final String LIVE = "https://www.xiaohongshu.com/livelist";
    private static final String MESSAGES = "https://www.xiaohongshu.com/chat";
    private static final int PICK_FILE = 4102;
    private static final String WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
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
        if (getPreferences().getBoolean("clear_cache_on_exit", false)) webView.clearCache(true);
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 && getIntent() != null && getIntent().hasExtra("redlite_test_html")) { webView.loadDataWithBaseURL("https://www.xiaohongshu.com/explore", getIntent().getStringExtra("redlite_test_html"), "text/html", "UTF-8", null); } else if (state == null) webView.loadUrl(HOME); else webView.restoreState(state);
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
        settingsFab.setTextSize(16);
        settingsFab.setAlpha(0.48f);
        settingsFab.setTextColor(Color.DKGRAY);
        settingsFab.setGravity(Gravity.CENTER);
        settingsFab.setBackgroundColor(Color.TRANSPARENT);
        settingsFab.setElevation(0f);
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
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setRenderPriority(WebSettings.RenderPriority.HIGH);
        s.setOffscreenPreRaster(true);
        s.setUserAgentString(WEB_UA);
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
                ps.setUserAgentString(WEB_UA);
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
            if (isXhsHost(uri.getHost())) webView.loadUrl("http".equals(scheme) ? uri.buildUpon().scheme("https").build().toString() : uri.toString());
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
            if (isXhsHost(uri.getHost())) {
                if ("http".equals(scheme)) { webView.loadUrl(uri.buildUpon().scheme("https").build().toString()); return true; }
                return false;
            }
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
        webView.post(() -> {
            if (webView != null) webView.evaluateJavascript("window.__redliteApplyCalled=true;" + js, null);
        });
    }
    private void hideVideoView() {
        if (customView == null) return;
        ((ViewGroup)getWindow().getDecorView()).removeView(customView);
        customView = null;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        if (customViewCallback != null) { customViewCallback.onCustomViewHidden(); customViewCallback = null; }
    }

    String buildResponsivePageFixScript() {
        return "(function(){try{window.__redliteApplyCalled=true;"
            + "if(!document.getElementById('redlite-responsive-fixes')){"
            + "var css='.note-container .media-container{width:100%!important;max-height:82vh!important;overflow:hidden!important}'+'.note-container .media-container:has(img:only-child),.note-container .media-container:has(video:only-child){display:grid!important;place-items:center!important}'+"
            + "'.note-container .media-container img,.note-container .media-container video{display:block!important;width:auto!important;height:auto!important;max-width:100%!important;max-height:82vh!important;object-fit:contain!important;margin:0 auto!important;align-self:center!important;flex:0 1 auto!important}'+"
            + "'.note-container .media-container video{background:#000}'+"
            + "'.note-container .media-container video:fullscreen,.note-container .media-container video:-webkit-full-screen{width:100vw!important;height:100vh!important;max-width:100vw!important;max-height:100vh!important;object-fit:contain!important;margin:auto!important}'+"
            + "[class*=note-detail] [class*=media] img,[class*=noteDetail] [class*=media] img,[class*=note-detail] [class*=media] video,[class*=noteDetail] [class*=media] video{display:block!important;max-width:100%!important;max-height:82vh!important;width:auto!important;height:auto!important;object-fit:contain!important;margin-left:auto!important;margin-right:auto!important}';"
            + "var st=document.createElement('style');st.id='redlite-responsive-fixes';st.textContent=css;(document.head||document.documentElement).appendChild(st);}"
            + "function fixMedia(root){var scope=root&&root.querySelectorAll?root:document;scope.querySelectorAll('video').forEach(function(v){try{v.loop=false;v.removeAttribute('loop');if(!v.dataset.redliteEnded){v.dataset.redliteEnded='1';v.addEventListener('ended',function(){try{v.pause();}catch(e){}},false);}}catch(e){}});}"
            + "fixMedia(document);if(!window.__redliteMediaObserver){window.__redliteMediaObserver=new MutationObserver(function(ms){ms.forEach(function(m){m.addedNodes&&m.addedNodes.forEach(function(n){if(n.nodeType===1){if(n.matches&&n.matches('video'))fixMedia(n.parentNode||document);else fixMedia(n);}});});});window.__redliteMediaObserver.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['loop']});}"
            + "if(!window.__redliteLifecycle){window.__redliteLifecycle=1;var stop=function(){try{if(window.RedLiteBridge&&window.RedLiteBridge.isBackgroundPlaybackAllowed&&window.RedLiteBridge.isBackgroundPlaybackAllowed())return;document.querySelectorAll('video,audio').forEach(function(m){try{m.pause();m.autoplay=false;m.removeAttribute('autoplay');}catch(e){}});if(window.AudioContext){} }catch(e){}};document.addEventListener('visibilitychange',function(){if(document.hidden)stop();});window.addEventListener('pagehide',stop);window.addEventListener('pageshow',function(){fixMedia(document);});}"
            + "}catch(e){window.__redlitePatchError=String(e);}})();";
    }

    void applyResponsivePageFixes() {
        if (webView == null) return;
        webView.evaluateJavascript("window.__redliteApplyCalled=true;" + buildResponsivePageFixScript(), null);
    }

    private final class MediaBridge {
        @JavascriptInterface public boolean isBackgroundPlaybackAllowed() { return getPreferences().getBoolean("background_video", false); }
        @JavascriptInterface public void download(String rawUrl, String name) { runOnUiThread(() -> enqueueMediaDownload(rawUrl, name)); }
        @JavascriptInterface public void showResources(String json) { runOnUiThread(() -> showResourcePicker(json)); }
    }

    private void showResourcePicker(String json) {
        try {
            JSONArray array = new JSONArray(json);
            ArrayList<JSONObject> items = new ArrayList<>();
            ArrayList<String> labels = new ArrayList<>();
            for (int i=0;i<array.length();i++) {
                JSONObject item=array.optJSONObject(i); if(item==null) continue;
                String url=item.optString("url","");
                if(!url.startsWith("https://")&&!url.startsWith("http://")) continue;
                items.add(item); String type=item.optString("type","资源");
                String host=Uri.parse(url).getHost();
                labels.add(("video".equals(type)?"🎬 ":"gif".equals(type)?"GIF ":"🖼 ")+item.optString("name",type)+" · "+(host==null?"资源":host)+(url.toLowerCase(Locale.ROOT).contains(".m3u8")?"（流媒体，可能无法直接下载）":""));
            }
            if(items.isEmpty()){Toast.makeText(this,"当前帖子未发现可直接下载的公开资源",Toast.LENGTH_SHORT).show();return;}
            boolean[] checked=new boolean[items.size()];
            new AlertDialog.Builder(this).setTitle("发现 "+items.size()+" 个资源")
                .setMultiChoiceItems(labels.toArray(new String[0]),checked,(d,w,c)->checked[w]=c)
                .setPositiveButton("下载所选",(d,w)->{int count=0;for(int i=0;i<items.size();i++)if(checked[i]){JSONObject item=items.get(i);enqueueMediaDownload(item.optString("url"),item.optString("type","redlite"));count++;}if(count==0)Toast.makeText(this,"未选择资源",Toast.LENGTH_SHORT).show();})
                .setNegativeButton("取消",null).show();
        } catch(Exception e){Toast.makeText(this,"无法解析当前页面资源",Toast.LENGTH_SHORT).show();}
    }
    private void enqueueMediaDownload(String rawUrl, String prefix) {
        try {
            Uri uri = Uri.parse(rawUrl);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || !isXhsHost(uri.getHost()) && (uri.getHost()==null || !uri.getHost().toLowerCase(Locale.ROOT).endsWith("xhscdn.com"))) {
                Toast.makeText(this, "仅支持下载小红书页面提供的媒体资源", Toast.LENGTH_SHORT).show(); return;
            }
            String path = uri.getLastPathSegment();
            String file = path == null ? "" : path;
            if (file.isEmpty() || !file.contains(".")) {
                String lower = rawUrl.toLowerCase(Locale.ROOT);
                String ext = lower.contains(".gif") ? ".gif" : lower.contains(".webp") ? ".webp" : lower.contains(".png") ? ".png" : lower.contains(".mp4") ? ".mp4" : ".jpg";
                file = prefix + "-" + System.currentTimeMillis() + ext;
            }
            file = file.replaceAll("[^a-zA-Z0-9._-]", "_");
            DownloadManager.Request req = new DownloadManager.Request(uri);
            req.setTitle(file);
            if (file.toLowerCase(Locale.ROOT).endsWith(".gif")) req.setMimeType("image/gif");
            else if (file.toLowerCase(Locale.ROOT).endsWith(".webp")) req.setMimeType("image/webp");
            else if (file.toLowerCase(Locale.ROOT).endsWith(".png")) req.setMimeType("image/png");
            else if (file.toLowerCase(Locale.ROOT).endsWith(".mp4")) req.setMimeType("video/mp4");
            else if (file.toLowerCase(Locale.ROOT).endsWith(".jpg") || file.toLowerCase(Locale.ROOT).endsWith(".jpeg")) req.setMimeType("image/jpeg");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            String cookie = CookieManager.getInstance().getCookie(rawUrl);
            if (cookie != null) req.addRequestHeader("Cookie", cookie);
            req.addRequestHeader("User-Agent", webView.getSettings().getUserAgentString());
            req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, file);
            ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(req);
            Toast.makeText(this, "已加入下载队列", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "下载失败：" + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }

    private void stopAllWebMedia() {
        if (webView == null) return;
        // Pause HTML media before suspending the WebView. Never freeze process-wide WebView timers.
        webView.evaluateJavascript("(function(){try{document.querySelectorAll('video,audio').forEach(function(m){try{m.pause();m.autoplay=false;m.removeAttribute('autoplay');m.loop=false;m.removeAttribute('loop');if(!m.dataset.redliteMuteSaved)m.dataset.redliteMuteSaved=m.muted?'1':'0';m.muted=true;}catch(e){}});}catch(e){}})();",
            value -> { if (webView != null) webView.onPause(); });
    }

    @Override protected void onPause() {
        if (!getPreferences().getBoolean("background_video", false)) stopAllWebMedia();
        if (playbackStopper != null) playbackHandler.removeCallbacks(playbackStopper);
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (webView != null) { webView.onResume(); webView.resumeTimers(); webView.evaluateJavascript("(function(){document.querySelectorAll('video,audio').forEach(function(m){if(m.dataset.redliteMuteSaved){m.muted=m.dataset.redliteMuteSaved==='1';delete m.dataset.redliteMuteSaved;}});})();", null); }
        int minutes = getPreferences().getInt("playback_timer_minutes", 0);
        if (minutes > 0) {
            if (playbackStopper != null) playbackHandler.removeCallbacks(playbackStopper);
            playbackStopper = () -> {
                stopAllWebMedia();
                Toast.makeText(this, "已到达定时播放时长，媒体已暂停", Toast.LENGTH_SHORT).show();
            };
            playbackHandler.postDelayed(playbackStopper, minutes * 60L * 1000L);
        }
    }

    private void showSettings() {
        String[] choices = {
            "允许后台播放：" + (getPreferences().getBoolean("background_video", false) ? "已开启" : "已关闭"),
            "定时播放时长：" + getPreferences().getInt("playback_timer_minutes", 0) + " 分钟",
            "清理网页缓存（保留登录 Cookie）",
            "重新打开首页",
            "退出/下次启动时清理缓存：" + (getPreferences().getBoolean("clear_cache_on_exit", false) ? "已开启" : "已关闭"),
            "预览并选择下载资源（图片 / GIF / 视频）",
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
            } else if (which == 4) {
                boolean enabled = !getPreferences().getBoolean("clear_cache_on_exit", false);
                getPreferences().edit().putBoolean("clear_cache_on_exit", enabled).apply();
                Toast.makeText(this, "退出/启动清理缓存" + (enabled ? "已开启" : "已关闭"), Toast.LENGTH_SHORT).show();
            } else if (which == 5) {
                String js = "(function(){try{var out=[],seen={};function add(u,t){if(u&&/^https?:/i.test(u)&&!seen[u]){seen[u]=1;out.push({url:u,type:t,name:t});}}"
                    + "var root=document.querySelector('article,[class*=note-detail],[class*=noteDetail],[class*=note-content]')||document.body;"
                    + "root.querySelectorAll('video').forEach(function(v){add(v.currentSrc||v.src,'video');v.querySelectorAll('source').forEach(function(x){add(x.src,'video');});});"
                    + "performance.getEntriesByType('resource').forEach(function(e){if(/\\.(mp4|m3u8|mov)([?#]|$)/i.test(e.name)&&/xhscdn|xiaohongshu/i.test(e.name))add(e.name,'video');});"
                    + "root.querySelectorAll('img').forEach(function(x){var u=x.currentSrc||x.src,p=x.closest('[class*=avatar],[class*=Avatar],[class*=emoji],[class*=Emoji],[class*=icon],[class*=Icon],[class*=comment],[class*=Comment]'),r=x.getBoundingClientRect();if(!p&&x.naturalWidth>=240&&x.naturalHeight>=160&&r.width>=100&&r.height>=80)add(u,/\\.gif([?#]|$)/i.test(u)?'gif':'image');});"
                    + "window.RedLiteBridge.showResources(JSON.stringify(out));}catch(e){alert('资源扫描失败');}})();";
                webView.evaluateJavascript(js, null);
            } else {
                new AlertDialog.Builder(this).setTitle("关于 RedLite")
                    .setMessage("RedLite 0.8.2\\n第三方小红书网页容器；登录与内容由官方网页提供。")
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
            if (getPreferences().getBoolean("clear_cache_on_exit", false)) webView.clearCache(true);
            CookieManager.getInstance().flush();
            webView.stopLoading(); webView.setWebChromeClient(null); webView.setWebViewClient(null); webView.destroy();
        }
        super.onDestroy();
    }
}