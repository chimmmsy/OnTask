# OnTask — Android prototype 0.1.0

**This is native Android source, not an APK.** The authoring environment did not have an Android SDK, Android build tools, Gradle, or a Java compiler, so the project has not been compiled, installed, or device-tested. Build and test on a real Android device before relying on it. No WebView, internet permission, account, analytics, or third-party libraries are required.

## What is included

- Dark OnTask branding, with the green timer/checkmark icon.
- Work (60 min), Gym (90 min), and editable Custom (25 min) modes, each with locally saved app selections and durations.
- Select actual installed launchable apps, including WhatsApp, Messenger, Facebook and TikTok when installed. App icons come from the local package manager.
- An explicitly consented AccessibilityService that listens only for window state changes and matches the foreground package against the chosen block list. A focus overlay is intended to intercept interaction with a selected app during an active session.
- Five random arithmetic questions in succession, resetting on an incorrect answer, and a 15-second cooldown to disarm via OnTask.
- Phone, emergency services, device settings, system UI, home/launcher and OnTask excluded from blocking. The user can always disable the service or uninstall the app. No attempt is made to prevent these Android controls.
- Time stored locally, based on monotonic elapsed time during the same boot and wall-time fallback after a reboot. No session history.

## Build a test APK (Android Studio, Windows)

1. Install Android Studio from https://developer.android.com/studio and run setup. In SDK Manager install Android SDK Platform 35 and Build Tools 34.0.0.
2. Unzip this project and open the **OnTask-Android** folder (the folder containing settings.gradle).
3. In Android Studio, use Gradle 8.9 and Gradle JDK 17 (Android Gradle Plugin 8.7.3). If Studio requests a Gradle distribution, choose Gradle 8.9 or install it from https://gradle.org/releases/. The Gradle wrapper JAR is not bundled.
4. Allow Gradle sync to finish. Choose Build > Generate App Bundles or APKs > Generate APKs (menu names may vary), or in the Terminal with Gradle available run:
   ```powershell
   gradle :app:assembleDebug
   ```
5. The debug-signed result should be **app/build/outputs/apk/debug/app-debug.apk**. If the build fails, retain the Gradle error output.

Alternatively, the included GitHub Actions workflow builds the same test APK. Create a private GitHub repository, upload the contents of this folder to its root including .github/workflows/build-apk.yml, and run the "Build OnTask test APK" workflow in Actions. Download the OnTask-debug-apk artifact, unzip it, and transfer app-debug.apk to the phone. The workflow has not been run here.

## Test on your Samsung

1. Transfer your own debug APK to your phone and open it with the file manager. Android may ask you to allow installation from that source; allow only for your trusted APK and turn that permission back off afterwards.
2. Open OnTask. Tap Enable app blocking, read the data-access explanation, and agree only if comfortable. In Samsung Settings > Accessibility > Installed apps, turn on OnTask app blocking. Android may restrict Accessibility for sideloaded apps. If the OS will not permit it, use the official Android Studio/ADB testing workflow instead of altering device security safeguards.
3. Set one minute in Custom mode. Choose one nonessential app (e.g. TikTok). Start the session and open the chosen app.
4. Confirm the focus screen appears, its timer updates, and Return home takes you back to the launcher. Confirm that the Phone app and Settings still open normally.
5. Open OnTask and tap Disarm session. Verify wrong answers reset the count, five correct answers start the cooldown, and the timer continues. The session should end only after confirming when the cooldown finishes or the normal timer expires.
6. Repeat with an unselected app; it should remain usable. Test with the screen locked and unlocked, a notification, a split-screen app, and after reboot. Samsung One UI behavior is not verified; an OEM may disable or kill the service, and window events or multi-window behavior may be inconsistent. In those cases blocking can fail open. Do not rely on this for safety-critical or parental enforcement.

## Before any Google Play release

This is a debug prototype. Do not publish a debug APK. Verify Android 26–35+ behavior on real devices and current Play target-SDK requirements; set up release signing owned by you. Google Play requires the appropriate Accessibility API declaration and affirmative in-app consent/disclosure when a non-accessibility-tool app uses the API. Verify current policy and prepare a privacy policy, listing, and demonstration video. App package ID com.ontask.focus is provisional; verify name and identity availability.

Official references:
- https://developer.android.com/studio
- https://developer.android.com/build/releases/agp-8-7-0-release-notes
- https://support.google.com/googleplay/android-developer/answer/10964491
