# ZORA — Sleep, Recovery & Focus Companion

## Download & Install on Mobile (APK, Not Code Files)

When you download a repository as a ZIP on GitHub, you only get source code files. To install **ZORA** directly on an Android phone as an app:

1. Push this project to your GitHub repository (branch `main` or `master`).
2. GitHub Actions (`.github/workflows/build-android-apk.yml`) automatically compiles the Android project and attaches a ready-to-install **`ZORA-Android-v1.0.apk`** to **Releases**.
3. On your Android phone, open your GitHub repository's **Releases** page:
   `https://github.com/<your-username>/<your-repo>/releases/latest`
4. Under **Assets**, tap **`ZORA-Android-v1.0.apk`** to download the app file.
5. Tap the downloaded `.apk`, allow **Install unknown apps** if prompted, and tap **Install**.

> You can also export or share the `.apk` file directly from inside the **ZORA** app under **Profile → Download & Share App**.

## Building Locally

If you want to build the APK yourself with Android Studio or Gradle:

```bash
base64 -d debug.keystore.base64 > debug.keystore
cp .env.example .env
./gradlew :app:assembleDebug
```

The generated APK will be at `app/build/outputs/apk/debug/app-debug.apk`.
