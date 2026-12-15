# Changelog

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
