# HyperIsland Pro for ahmet.m4

Native Android Studio project targeting Redmi 12 / HyperOS 2 / Android 15.

## Build
1. Install Android Studio (current stable) and Android SDK Platform 35.
2. Open this folder in Android Studio and allow Gradle sync.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install the generated debug APK on the Redmi 12.

## First launch
- Allow **Display over other apps** from the first setup button.
- Enable **Notification access** for HyperIsland Pro from the second button.
- Tap **START HYPERISLAND**.
- Android 13+ may ask for notification permission.

## Current foundation
- Floating pill overlay with expandable premium dark UI.
- Battery percentage and charging-state indicator.
- Recent notification title/text (after notification access is enabled).
- Media play/pause/previous/next when a media session is exposed by the player.
- Simple elapsed timer display.

## Important limitations / next iteration
- Blur is represented by a translucent dark surface with a subtle border. True background blur depends on Android/HyperOS window blur support and should be added after device testing.
- Call-state UI is not wired in this first foundation; Android permission and telephony behavior vary by device/region.
- Notification access exposes notification content. Use only on your own device and keep access enabled only if you want this feature.
- Xiaomi battery/background management may stop overlays; allow the app to run in the background if HyperOS prompts you.
- This is a starter implementation, not a tested release APK. Build and test on the target phone before daily use.
