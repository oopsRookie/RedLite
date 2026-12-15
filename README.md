# RedLite 0.2.0

A native Android client prototype with a Xiaohongshu-inspired feed layout. The content in this build is local demo content; it does not connect to Xiaohongshu or use private endpoints.

## Product decisions
- Java + Android Views (no WebView, no Compose, no third-party runtime dependencies).
- minSdk 26 (Android 8.0), targetSdk 28 for this early device-compatibility prototype.
- RecyclerView + StaggeredGridLayoutManager two-column masonry feed with view recycling.
- Five-item bottom navigation, feed channel tabs, search entry, two-column card feed, note-detail preview, profile and settings.
- Settings include opt-in foreground background-service switch, boot-start switch, media-cache quota (256 MB / 512 MB / 1 GB / 2 GB / unlimited), cache usage and clear-cache action.
- Background service is deliberately idle in this version: it posts an ongoing notification but does not poll, sync or make network requests. Actual background work should only be added when there is a user-visible, authorized feature to perform.
- `MediaCache` separates disposable media cache from persistent user data and includes an oldest-first quota trimming helper. The feed currently uses local gradient placeholders, so the cache manager is infrastructure for the real media loader.

## MIUI 12.5 notes
The app exposes controls but cannot silently override MIUI's own autostart/battery policies. Users may also need to allow Autostart and set the app's battery policy in MIUI Security / App battery saver. Android/MIUI can still stop background work under system restrictions.

## API feasibility
The UI and storage architecture are ready to receive an authorized API adapter. The official open platform permissions must be checked against the actual app account and approved scopes. This project intentionally does not implement cookie extraction, private API reverse engineering, signature bypass, or scraping.

## Build
Requires JDK 17, Android SDK Platform 35, Android Gradle Plugin 8.7.3 and Gradle 8.9.

```bash
gradle --no-daemon assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions
Push the project folder contents to a GitHub repository. The workflow `.github/workflows/android.yml` builds a debug APK on each push to main/master and uploads `RedLite-debug-apk`. It can also be started manually from Actions.

## Next engineering steps
1. Replace demo cards with RecyclerView + StaggeredGridLayoutManager, diff-based updates and real image placeholders.
2. Implement a bounded image downloader and call `MediaCache.trim()` after each cache write.
3. Add SQLite schema for local history, saved notes, and user settings; never store disposable media in persistent app data.
4. Integrate only documented, approved API scopes and test OAuth.
5. Implement background sync only when an authorized sync endpoint and a user-visible reason exist.
