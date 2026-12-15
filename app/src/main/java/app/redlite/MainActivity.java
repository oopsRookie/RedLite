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
        s.setMediaPlaybackRequiresUserGesture(false);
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
        // Conservative CSS guardrails: keep media and overlays within the phone viewport.
        String js = "(function(){try{" +
            "var id='redlite-responsive-fixes';var old=document.getElementById(id);if(old)old.remove();" +
            "var st=document.createElement('style');st.id=id;" +
            "st.textContent='html,body{max-width:100vw!important;overflow-x:hidden!important}'+" +
            " '*,*:before,*:after{box-sizing:border-box} img,video,canvas,iframe{max-width:100%!important} '+" +
            " 'video{object-fit:contain;max-height:90vh} [role=dialog],[class*=dialog],[class*=Dialog],[class*=modal],[class*=Modal]{max-width:100vw!important} '+" +
            " 'input,textarea{max-width:100%}';document.documentElement.appendChild(st);" +
            "var fix=function(){document.querySelectorAll('img,video,canvas,iframe').forEach(function(el){if(el.getBoundingClientRect().width>window.innerWidth){el.style.maxWidth='100%';el.style.height='auto';}});};" +
            "fix();if(!window.__redliteResizeFix){window.__redliteResizeFix=true;window.addEventListener('resize',fix,{passive:true});}" +
            "}catch(e){}})();";
        webView.evaluateJavascript(js, null);
    }

    private void showSettings() {
        String[] choices = {"隐藏底部「直播」入口：" + (hideLive ? "已开启" : "已关闭"), "清理网页缓存（保留登录 Cookie）", "重新打开首页", "关于 RedLite"};
        new AlertDialog.Builder(this).setTitle("设置").setItems(choices, (d, which) -> {
            if (which == 0) {
                hideLive = !hideLive;
                getPreferences().edit().putBoolean("hide_live", hideLive).apply();
                applyTabVisibility();
            } else if (which == 1) {
                webView.clearCache(true);
                Toast.makeText(this, "网页缓存已清理，登录 Cookie 保留", Toast.LENGTH_SHORT).show();
            } else if (which == 2) webView.loadUrl(HOME);
            else new AlertDialog.Builder(this).setTitle("关于 RedLite").setMessage("RedLite 0.5.0\n第三方小红书网页容器；登录与内容由官方网页提供。").setPositiveButton("知道了", null).show();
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