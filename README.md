# RedLite

RedLite is an independent Android WebView client for the official Xiaohongshu website. It is not affiliated with Xiaohongshu.

## 0.5.0

- Removed the app-owned bottom navigation row so the official website navigation is not duplicated.
- Removed the full-width RedLite/refresh/settings toolbar; settings now use a compact draggable floating control.
- Added conservative viewport overflow and media-width CSS guardrails after page load.

## 0.4.0

- Bottom navigation modeled on Batared: 首页、直播、消息、主页.
- Settings can hide or show the live tab.
- WebView enables JavaScript, DOM storage, first- and third-party cookies, multiple windows and a Chrome desktop user agent, following Batared's public implementation approach.
- Handles popup windows, file chooser (including multiple selection), full-screen HTML5 video and back navigation.
- Routes Xiaohongshu links internally and other web links externally.
- Avoids treating audio/video MIME responses as ordinary file downloads.
- Enables hardware-accelerated WebView rendering and retains the WebView's normal HTTP cache.

## Requirements

- Android 8.0 (API 26) or newer
- JDK 17
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- compileSdk 35

## Build

```bash
gradle --no-daemon assembleDebug
```

GitHub Actions uploads the debug APK as the `RedLite-debug-apk` artifact.

## Performance note

Telegram Android is a native application with native views, data models, networking and media/cache pipelines. RedLite renders Xiaohongshu's website inside Android WebView, so Telegram's native scrolling and first-frame performance cannot be transplanted into a website container. This version enables hardware acceleration and avoids adding costly custom scripts before first paint, but first load still depends on Xiaohongshu's server, network, WebView engine and device. Persistent WebView cache should help repeat visits; it cannot guarantee a fixed load time.

## Important limitations

- The official website owns content, account authentication and social actions. Website features may differ from the official Android app.
- The desktop user agent is used to match Batared's current approach; the website may change its responsive layout at any time.
- No private API, cookie extraction, signature bypass, captcha bypass or access-control circumvention is implemented.
- Login credentials are entered only into the official website. RedLite does not read or upload passwords.
- Login may still be limited by Xiaohongshu's website risk controls, verification and WebView compatibility.
- Some media and upload flows may not work on every device.
- External non-Xiaohongshu links are opened by Android.

## References

- Batared (MIT): https://github.com/XiaoshengTongxue/Batared
- Telegram for Android (GPL-2.0): https://github.com/TelegramMessenger/Telegram-Android
- Xiaohongshu accessibility engineering article: https://developer.android.com/stories/apps/xiaohongshu
