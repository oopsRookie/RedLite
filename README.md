# RedLite

RedLite is a lightweight Android WebView shell for the official Xiaohongshu website. It is an independent third-party project and is not affiliated with Xiaohongshu.

## 0.3.0 - real website integration

- Loads https://www.xiaohongshu.com/ directly in Android WebView.
- Website-provided login, browsing, search and interactions remain on the official website.
- WebView JavaScript, DOM storage and first-party cookies are enabled so the site can operate normally; login cookies remain in the app's WebView storage.
- Supports Android's file picker for website upload forms and Android DownloadManager for ordinary downloadable links.
- Back navigation, refresh, loading progress, network error retry and basic settings.
- Cache clearing does not intentionally clear login cookies.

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

## Important limitations

- This app displays the official website; it does not provide a separate native Xiaohongshu feed or private data API.
- Available content and features depend on Xiaohongshu's current website, account permissions, network, region, WebView version and platform risk controls. Website behavior may differ from the official Android app.
- No undocumented/private API, cookie extraction, signature bypass, captcha bypass or access-control circumvention is implemented.
- Login credentials are entered only into the official website. RedLite does not read or upload passwords.
- Some media types or upload flows may not be supported by the website/WebView on every device.
- External non-Xiaohongshu links are opened by the system.

## Reference

The implementation direction is informed by the public Batared project (MIT): https://github.com/XiaoshengTongxue/Batared. RedLite is independently implemented and does not copy its application source files.
