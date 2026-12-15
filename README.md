# RedLite

RedLite is a native Android UI prototype inspired by Xiaohongshu. It uses Java, Android Views and RecyclerView; it does not use WebView or Compose.

## Requirements
- Android 8.0 (API 26) or newer
- JDK 17 for the CI build
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- compileSdk 35

## Current scope (0.2.0)
- Home feed with a two-column staggered RecyclerView layout
- Local demo note detail, discovery/search screen, messages placeholder and profile/settings screens
- Optional foreground-service shell and boot-start preference
- Media-cache directory, quota setting, size display and manual clear operation

## Important limitations
- Feed content and covers are local demonstration data, not live Xiaohongshu content.
- Login, publishing, shopping, messages, search and synchronization are placeholders.
- No private endpoints, cookie extraction, signature bypass, scraping or undocumented APIs are used.
- The foreground service currently displays a notification only; it does not synchronize data.
- Media cache trimming utility exists, but there is not yet a media download/write pipeline that invokes it automatically.

## Build
```bash
gradle --no-daemon assembleDebug
```
The GitHub Actions workflow builds `app/build/outputs/apk/debug/app-debug.apk` and uploads it as the `RedLite-debug-apk` artifact.

## Status
This is an early UI prototype. A successful CI build and real-device behavior still need to be verified before treating it as an install-ready release.
