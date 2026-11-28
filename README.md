# Scroll Stop

An offline Android app that gives you a deliberate ending to an Instagram or YouTube session. It starts with a 30-scroll limit and a 15-minute limit; reaching either enabled limit shows a pause screen. Both limits are adjustable and can be turned off individually. You can also set daily reminders.

## Install

Open the [Scroll Stop install page](https://dabestthebest.github.io/scroll-stop/) on your Android phone (Android 8.0+), tap **Download Scroll Stop**, and open the downloaded APK. Then open the app and follow its setup guide. The install page also explains the Android prompts you might see.

Hold the ring on a real pause to see your stats and return to your home screen. **5 more minutes** is available once per session. The practice pause doesn’t change your stats or leave the app.

A session resets after three minutes away from the selected apps or after a completed pause. The accessibility service tracks the whole selected app, not just Reels or Shorts. Scroll counts are estimates based on Android accessibility events; some app views may send extra events or none at all. Daily reminders are approximate (Android can delay them), do not ring, and wait for the next visit that day if you’re away. Counts and settings are kept on-device; the app has no Internet permission and does not request access to window contents.

## Build

With JDK 17 and the Android SDK (platform 35 and build tools 34.0.0):

```sh
./gradlew assembleDebug testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. To install with Android platform-tools: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

### Publish a release

Configure GitHub Pages to use **GitHub Actions**. Set the repository's Actions secrets: `SCROLLSTOP_KEYSTORE_B64` (single-line base64 of the release keystore), `SCROLLSTOP_STORE_PASSWORD`, `SCROLLSTOP_KEY_PASSWORD`, and `SCROLLSTOP_KEY_ALIAS`. Keep the release key backed up outside the repository; Android requires the same signing key for future updates.

For a local signed build, set the same environment variables (or use `SCROLLSTOP_KEYSTORE_PATH` instead of `SCROLLSTOP_KEYSTORE_B64`) and run `./gradlew assembleRelease`. On GitHub, pushing a `v*` tag runs the signed build and publishes `ScrollStop.apk` to Releases.
