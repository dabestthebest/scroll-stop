# Scroll Stop

An offline Android app that gives you a deliberate ending to an Instagram or YouTube session. It starts with a 30-scroll limit and a 15-minute limit; reaching either enabled limit shows a pause screen. Both limits are adjustable and can be turned off individually. You can also set daily reminders.

1. Install the debug APK (Android 8.0+), open **Scroll Stop**, and choose **Enable Scroll Stop**.
2. In Android’s Accessibility settings, find **Scroll Stop** (often under Installed or Downloaded apps) and turn it on. If Android blocks accessibility for a sideloaded app, open **Settings → Apps → Scroll Stop**, use the three-dot menu to **Allow restricted settings**, then return to Accessibility. Only do this for an APK you trust.
3. Choose your apps and limits, or use **Try the pause screen** to practice. A real pause shows your stats. Hold the ring until it fills, then Scroll Stop returns you to your home screen. **5 more minutes** is available once per session. The preview doesn’t change your stats or leave the app.

A session resets after three minutes away from the selected apps or after a completed pause. The accessibility service tracks the whole selected app, not just Reels or Shorts. Scroll counts are estimates based on Android accessibility events; some app views may send extra events or none at all. Daily reminders are approximate (Android can delay them), do not ring, and wait for the next visit that day if you’re away. Counts and settings are kept on-device; the app has no Internet permission and does not request access to window contents.

## Build

With JDK 17 and the Android SDK (platform 35 and build tools 34.0.0):

```sh
./gradlew assembleDebug testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. To install with Android platform-tools: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
