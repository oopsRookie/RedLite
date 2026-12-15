# Changelog

## 0.8.3
- Reapply responsive media rules safely after dynamic page changes and browser history restoration; center single-image/video media without forcing multi-image galleries into a flex layout.
- Disable video looping and pause media on page hide/background visibility changes; preserve WebView timers to avoid freezing SPA controls on return.
- Keep the existing official-site desktop user agent and default WebView HTTP cache behavior.


## 0.8.2
- Restore the previous responsive note-media sizing and centered contain behavior using narrowly scoped selectors, preserving the official multi-image layout.
- Stop page media when background playback is disabled without pausing global WebView timers, preventing frozen SPA/player controls on foreground return.
- Keep the official desktop-web user agent for login compatibility.


## 0.8.1
- Restore the previously used desktop web user agent after the mobile user agent caused Xiaohongshu to route the embedded browser into its app-download flow; retain normal website login and cookie support.


## 0.8.0
- Switch to a mobile Chrome user agent so the app requests the mobile web experience instead of the desktop QR-login layout.
- Suspend WebView media and JavaScript timers when background playback is disabled; resume WebView timers on foreground return.
- Remove injected page-wide CSS to reduce SPA layout shifts and flashing during note navigation.
- Make the floating settings icon transparent and visually quieter.
- Replace broad image/video downloads with a note-scoped resource scan and multi-select resource list; GIF resources are recognized.

## 0.7.0
- Upgrade in-app Xiaohongshu HTTP navigations to HTTPS and add narrowly scoped legacy cleartext compatibility for Xiaohongshu/CDN domains.
- Remove injected image/video overlay controls that covered avatars, icons and media.
- Add on-demand current-note image and direct-video download actions under Settings; improve common media filename extensions.
- Pause both audio and video when background playback is disabled, and resume the WebView lifecycle correctly.
- Add an optional clear-web-cache-on-exit/startup setting while preserving login cookies.
- Keep responsive CSS-only media sizing and make the floating settings affordance less prominent.

## 0.6.0
- Added responsive note-media sizing and centered full-screen video constraints.
- Added clickable playback-rate and volume controls, double-tap/long-press seeking, and media download bridge for direct CDN URLs.
- Disabled autoplay without a user gesture; pause videos when the app moves to background by default.
- Added optional background playback and playback timer settings.

## 0.5.0
- Removed duplicate app-owned bottom navigation; the official website navigation remains visible.
- Replaced the top toolbar with a compact draggable floating settings control.
- Added conservative responsive CSS guardrails for horizontal overflow and media sizing.

## 0.4.0
- Added Batared-style 首页 / 直播 / 消息 / 主页 bottom tabs and a setting to hide the live tab.
- Enabled third-party cookies, multiple windows and a Chrome desktop user agent to improve website login compatibility.
- Added popup-window routing, HTML5 full-screen video handling and multi-file upload selection.
- Prevented audio/video MIME responses from being blindly passed to DownloadManager.
- Enabled hardware acceleration and avoided expensive first-paint script injection.

## 0.3.0
- Replaced the static demo feed with the official Xiaohongshu website in WebView.
- Added persistent first-party WebView cookies, DOM storage, upload file chooser and system download handling.
- Added refresh, progress, back navigation, network error retry and cache settings.
- Removed the misleading local demo-feed implementation.

## 0.2.0
- Initial native UI prototype (contains local demo data; superseded by 0.3.0).
