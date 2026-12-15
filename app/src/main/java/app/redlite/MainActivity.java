package app.redlite;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;
import java.util.Locale;

/**
 * RedLite 0.3.0 - a lightweight WebView shell for the official Xiaohongshu website.
 * The website owns its content, authentication and account actions.
 */
public final class MainActivity extends Activity {
    // Retained preference keys for existing helper classes.
    static final String PREF = "redlite_settings", BG = "background_enabled", BOOT = "autostart_enabled", LIMIT = "cache_limit_mb";
    private static final String HOME_URL = "https://www.xiaohongshu.com/";
    private static final int PICK_FILE = 4102;
    private WebView webView;
    private ProgressBar progress;
    private TextView status;
    private ValueCallback<Uri[]> fileCallback;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(Color.WHITE);
        w.setNavigationBarColor(Color.WHITE);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildUi();
        configureWebView();
        if (state == null) webView.loadUrl(HOME_URL);
        else webView.restoreState(state);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        setContentView(root);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(14), dp(5), dp(10), dp(5));
        toolbar.setBackgroundColor(Color.WHITE);
        TextView brand = new TextView(this);
        brand.setText("RedLite");
        brand.setTextColor(Color.rgb(235, 55, 78));
        brand.setTextSize(20);
        brand.setTypeface(null, 1);
        toolbar.addView(brand, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button refresh = new Button(this);
        refresh.setText("刷新");
        refresh.setOnClickListener(v -> webView.reload());
        toolbar.addView(refresh);
        Button settings = new Button(this);
        settings.setText("设置");
        settings.setOnClickListener(v -> showSettings());
        toolbar.addView(settings);
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(52)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(235,55,78)));
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(2)));

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        webView = new WebView(this);
        content.addView(webView, new FrameLayout.LayoutParams(-1, -1));

        status = new TextView(this);
        status.setTextColor(Color.DKGRAY);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(28), dp(20), dp(28), dp(20));
        status.setBackgroundColor(Color.WHITE);
        status.setVisibility(View.GONE);
        content.addView(status, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER);
        bottom.setBackgroundColor(Color.WHITE);
        String[] labels = {"首页", "发现", "消息", "我"};
        for (String label : labels) {
            TextView item = new TextView(this);
            item.setText(label);
            item.setTextSize(14);
            item.setTextColor(Color.rgb(70,70,75));
            item.setGravity(Gravity.CENTER);
            item.setOnClickListener(v -> {
                // Avoid guessing undocumented routes. Keep navigation on the official site;
                // users can use its own tabs and links inside the page.
                if (!HOME_URL.equals(webView.getUrl())) webView.loadUrl(HOME_URL);
                else webView.evaluateJavascript("window.scrollTo(0,0)", null);
            });
            bottom.addView(item, new LinearLayout.LayoutParams(0, dp(48), 1));
        }
        root.addView(bottom, new LinearLayout.LayoutParams(-1, dp(48)));
    }

    private void configureWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadsImagesAutomatically(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setUserAgentString(s.getUserAgentString() + " RedLite/0.3.0");
        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, false);

        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeUrl(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return routeUrl(url);
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                status.setVisibility(View.GONE);
                progress.setVisibility(View.VISIBLE);
            }
            @Override public void onPageFinished(WebView view, String url) {
                progress.setVisibility(View.GONE);
                CookieManager.getInstance().flush();
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) showPageError();
            }
            @Override public void onSafeBrowsingHit(WebView view, WebResourceRequest request,
                    int threatType, SafeBrowsingResponse callback) {
                callback.backToSafety(true);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value);
                progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(intent, "选择要上传的文件"), PICK_FILE);
                    return true;
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    return false;
                }
            }
        });
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, length) -> {
            try {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setTitle(fileName(contentDisposition, url));
                request.setDescription("由 RedLite 下载");
                request.setMimeType(mimeType);
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) request.addRequestHeader("Cookie", cookie);
                if (userAgent != null) request.addRequestHeader("User-Agent", userAgent);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                        fileName(contentDisposition, url));
                ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);
                Toast.makeText(this, "已加入系统下载队列", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "无法下载此文件：" + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean routeUrl(String raw) {
        Uri uri;
        try { uri = Uri.parse(raw); } catch (Exception e) { return true; }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if ("http".equals(scheme) || "https".equals(scheme)) {
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (host.equals("xiaohongshu.com") || host.endsWith(".xiaohongshu.com") ||
                    host.equals("xhscdn.com") || host.endsWith(".xhscdn.com")) return false;
            try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
            catch (ActivityNotFoundException ignored) { }
            return true;
        }
        if ("intent".equals(scheme)) {
            try {
                Intent intent = Intent.parseUri(raw, Intent.URI_INTENT_SCHEME);
                if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
            } catch (Exception ignored) { }
            return true;
        }
        return true;
    }

    private String fileName(String disposition, String url) {
        String name = null;
        if (disposition != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("filename\\*=UTF-8''([^;]+)|filename=\"?([^\";]+)").matcher(disposition);
            if (m.find()) name = m.group(1) != null ? Uri.decode(m.group(1)) : m.group(2);
        }
        if (name == null || name.trim().isEmpty()) {
            String path = Uri.parse(url).getLastPathSegment();
            name = path == null || path.isEmpty() ? "redlite_download" : path;
        }
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private void showPageError() {
        status.setText("网页暂时无法加载。请检查网络后点击下方按钮重试。\n\n小红书网页的可用性由官方服务、网络环境和设备兼容性决定。");
        status.setVisibility(View.VISIBLE);
        Button retry = new Button(this);
        retry.setText("重新加载");
        retry.setOnClickListener(v -> { status.setVisibility(View.GONE); webView.reload(); });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        lp.bottomMargin = dp(36);
        ((ViewGroup)webView.getParent()).addView(retry, lp);
    }

    private void showSettings() {
        String[] choices = {"清理网页缓存（不会主动清除登录 Cookie）", "重新打开小红书首页", "关于 RedLite"};
        new AlertDialog.Builder(this).setTitle("设置").setItems(choices, (d, which) -> {
            if (which == 0) {
                webView.clearCache(true);
                Toast.makeText(this, "网页缓存已清理；登录状态保留", Toast.LENGTH_SHORT).show();
            } else if (which == 1) webView.loadUrl(HOME_URL);
            else new AlertDialog.Builder(this).setTitle("关于 RedLite")
                    .setMessage("RedLite 0.3.0\n第三方网页容器，与小红书官方无关。登录、内容和互动由小红书官方网页提供。")
                    .setPositiveButton("知道了", null).show();
        }).setNegativeButton("关闭", null).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                Uri uri = data.getData();
                if (uri != null) result = new Uri[]{uri};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (webView != null) webView.saveState(out);
        super.onSaveInstanceState(out);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (webView != null) {
            CookieManager.getInstance().flush();
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.destroy();
        }
        super.onDestroy();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
