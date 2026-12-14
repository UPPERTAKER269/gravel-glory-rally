# VUKA:CAR RACING — Android debug APK

This is a small, hardware-accelerated Android WebView shell for the **published** game at
https://gravel-glory-rally.lovable.app/. It requires internet. The game itself is not
bundled, so unpublished preview changes do not appear in this APK until published.

- Android 8.0+; a current Android System WebView and a WebGL 2-capable device are required.
- Sensor landscape, immersive fullscreen, keep-screen-on, persistent web storage.
- Connection failures show a retry screen; Back asks before exiting.
- No native JavaScript bridge, file access, cleartext traffic or SSL bypass.
- Debug-signed for direct testing, not a Play Store release.

## Build

Install JDK 17+, Android platform 35 and Android build-tools 35.0.0, then run:

```sh
JAVA_HOME=/path/to/jdk ANDROID_HOME=/path/to/android-sdk ./android-apk/build-debug.sh /tmp/vuka-apk
```

Output: `/tmp/vuka-apk/app-debug.apk`. Build output and debug signing keys remain outside
the repository. Set `VUKA_DEBUG_KEYSTORE` to an existing debug keystore to reuse its
signature. A different signing key requires uninstalling the previous package (which
also removes its local progress). Never commit a signing key.

## Install

Download `app-debug.apk` on an Android device, open it, and allow installation from
that browser or Files app when Android asks. Revoke that installation permission
once installed. Alternatively, use `adb install /tmp/vuka-apk/app-debug.apk` on a test device.

## Verify

```sh
python3 android-apk/package_test.py /tmp/vuka-apk/app-debug.apk
```

Signature and alignment are also checked by the build script. These checks do not
replace testing touch input, rendering, audio and online racing on a real Android device.
