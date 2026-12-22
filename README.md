# LuckyKeys

A lightweight Android on-screen keyboard (IME) with QWERTY letters, numbers/symbols, shift, delete, enter, and system keyboard switching.

## Install

Download `app-debug.apk` from the latest successful **Build LuckyKeys APK** GitHub Actions run, install it on Android, open LuckyKeys, tap **Enable LuckyKeys**, enable it in Android settings, then return and tap **Choose LuckyKeys**.

Android may ask you to confirm installation from your browser or file manager. Only install builds you trust.

## Build

```bash
gradle assembleDebug
```

The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy

LuckyKeys currently has no network permission, analytics, account, or remote service. Keystrokes are handled locally by Android's input method service.
