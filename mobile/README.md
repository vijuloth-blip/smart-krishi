# Smart Krishi Android app

The Android app is a Capacitor shell around the existing Smart Krishi mobile web application. It opens `https://namma-raitha-zspv.onrender.com`, so changes deployed to Render are available in the installed app the next time it loads online; most web-only fixes do not need a new APK.

## Build a debug APK on Windows

Install Node.js 24+, Java 21, and Android Studio with Android SDK platform 36. Then run:

```powershell
cd mobile
npm ci
npm run android:sync
cd android
.\gradlew.bat assembleDebug
```

The APK is at `mobile/android/app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions builds and stores an installable debug APK and an unsigned release AAB on every push to `main`. Render is configured to auto-deploy `main`, so production web changes are deployed from the same push. The workflow increments the Android version code on each build.

## Store release

The debug APK is for device installation/testing. The AAB is intentionally unsigned; publishing it requires a persistent upload key, Play Console app setup, and store listing/privacy disclosures. Do not commit an upload keystore or its password. Keep the package ID `com.smartkrishi.app` once the app is registered, because Play Store package IDs cannot be changed after publication.

The installed app loads the live Render service and therefore requires an internet connection and a working service. Store publication is not included in the debug APK workflow.
