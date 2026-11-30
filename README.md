# Earpiece Force

Earpiece Force is a Java/XML Android utility for testing the strongest **public, non-root** request available to an Android 11 app when a phone's call earpiece works but its main loudspeaker does not.

It is designed for the Realme C25Y (RMX3268) on Android 11 / API 30.

## Feasibility: what Android permits

### What happens during a real phone call

A cellular call is owned by Android's telephony stack. It can use `MODE_IN_CALL`, telephony audio policy, and vendor audio-HAL routing to direct call audio to the earpiece. On a particular Realme build, the vendor audio policy may also mix or route some other audio streams onto that path while the call is active. That observed behavior is not an Android API guarantee.

`MODE_IN_CALL` is not an available substitute for ordinary apps. The Android documentation says it is for the main telephony application and requires privileged `MODIFY_PHONE_STATE` access. This project does not request it, fake a call, talk to the telephony service, use hidden APIs, or require root.

### Closest legitimate alternative

An ordinary app may request `AudioManager.MODE_IN_COMMUNICATION`, which represents a voice/video chat use case. On Android 11, Android has no public API that explicitly selects `TYPE_BUILTIN_EARPIECE`; the closest available request is `setSpeakerphoneOn(false)` after the communication-mode request. On Android 12 and above, the app instead asks `setCommunicationDevice()` for an available built-in earpiece.

Those are **communication-audio** requests. They do not give an app control over the media stream belonging to YouTube, Facebook, Instagram, WhatsApp, Telegram, Chrome, a music player, a game, or notification sounds. Android's audio policy and the Realme audio HAL make that final choice.

So the honest result is:

- The app can reproduce a call-like **communication-mode request** without placing a call.
- It may cause other-app audio to use the earpiece on this specific device if the Realme policy happens to follow the communication route.
- It cannot promise, detect, or force system-wide earpiece routing on an unrooted phone.
- A successful `AudioManager` return value proves only that Android accepted/reported the request—not that sound is physically leaving the earpiece.

References: [AudioManager: `MODE_IN_COMMUNICATION` and `setMode`](https://developer.android.com/reference/android/media/AudioManager#MODE_IN_COMMUNICATION), [communication device selection (Android 12+)](https://developer.android.com/reference/android/media/AudioManager#setCommunicationDevice(android.media.AudioDeviceInfo)), and [audio device information](https://developer.android.com/reference/android/media/AudioDeviceInfo).

There is no public Realme/ColorOS routing contract for the RMX3268 that can establish the behavior in advance. Physical testing is required.

## What this app does

1. Saves the current audio mode and speakerphone preference in the running service's memory.
2. Requests `MODE_IN_COMMUNICATION`.
3. On Android 11, requests speakerphone **OFF** as the legacy communication-route preference.
4. On Android 12+, requests the listed built-in earpiece for communication audio.
5. Uses a foreground service and a persistent notification while you open another app.
6. Lets you record the result you physically heard, separately from the routing API status.
7. Restores the saved mode and speakerphone preference when you press **DISABLE & RESTORE**, use the notification action, or the service is ordinarily destroyed.

It deliberately does **not** request audio focus—doing that may interrupt the media app being tested. It also does not change any media/ring/call volume, use the microphone, create an audio player, record audio, capture other apps' audio, or create a fake call.

## Build an APK without Android Studio

The GitHub Actions workflow at `.github/workflows/android-build.yml` builds the debug APK on GitHub. You do not need Android Studio, a local JDK, Gradle, or an Android SDK.

1. Upload the contents of this `EarpieceForce` folder to your GitHub repository. Do not upload the outer `outputs` directory.
2. Push a branch or use **Actions → Build Earpiece Force APK → Run workflow**.
3. Open the completed workflow run and download the artifact named **Earpiece-Force-debug.apk**.
4. Transfer the downloaded APK to the Realme C25Y.
5. When Android asks, permit the app you used to open the APK (browser or file manager) to install unknown apps, then install it.

The workflow installs the Android 35 build platform, uses JDK 17 and Gradle 8.10.2, runs the available unit tests, and uploads the exact requested APK filename.

## Realme C25Y test plan

### Before every test

1. Disconnect Bluetooth, USB audio, wired headphones, and any cast device.
2. Set the normal phone volume to a safe level; communication mode may expose a different call-volume control.
3. Open Earpiece Force. In **LIVE DIAGNOSTICS**, note whether a **Built-in earpiece** is listed.
4. Tap **ENABLE EARPIECE TEST** and wait for the persistent notification.
5. Confirm the display says **Communication-mode request active**. This is not yet success.
6. Press Home; do not swipe away or disable the Earpiece Force notification.

### Test each app separately

For every item below, start playback, put the top of the phone close to your ear, and use the screen buttons to record the physical result. Return and tap **DISABLE & RESTORE** before starting a fresh test.

| App / audio type | Exact test |
| --- | --- |
| YouTube | Play a spoken video, then music/video content. |
| Facebook | Play a Feed video and a Reel. |
| Instagram | Play a Reel and a regular video. |
| WhatsApp | Play a voice message; test a regular media video separately. |
| Telegram | Play a voice message and a media video separately. |
| Chrome or another browser | Play a web video with audio. |
| Music app | Play a locally selected track or streaming track. |
| Game | Enable game sound and test gameplay audio. |
| Notification sounds | Send one normal notification while the test is enabled. |

Record one of these truthful outcomes for each app:

- **Heard through earpiece:** the device-specific media route followed the communication path in this test.
- **Did not use earpiece:** Realme/Android policy kept the app on the normal media route, or the broken main speaker received it.
- **No sound / unclear:** try only after restoring normal mode; do not treat a failed API request as a hardware failure.

### Safety and recovery

- Always use **DISABLE & RESTORE** after testing. The persistent notification also has a **Disable** action.
- If audio behaves strangely, disable the test first, then reboot the phone if normal audio does not return.
- Do not raise the communication/call volume suddenly; an earpiece is close to your ear.
- A force-stop can prevent normal cleanup callbacks. Reopening the app or rebooting returns the device to Android's normal audio-policy control.

## Permissions and privacy

The manifest requests only `FOREGROUND_SERVICE`, needed to keep a visible temporary routing request alive while you test other apps. It has no network, microphone, phone, storage, overlay, accessibility, notification-listener, or audio-capture permission.

## Project structure

```text
app/src/main/java/com/earpieceforce/app/
  MainActivity.java              UI and physical-test observations
  EarpieceRoutingService.java   foreground service and restoration
  AudioRoutingController.java   public routing requests only
  RoutePolicy.java              tested platform-policy facts
app/src/main/res/               dark XML interface
app/src/test/                   JUnit policy tests
.github/workflows/              online APK build
```
