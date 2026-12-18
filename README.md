# Mezura

An Android instrument dashboard with reading, habits, time tracking, Yearline and Trace.

## Build

Open the project in Android Studio with JDK 17 or newer and Android SDK 36 installed. Run `./gradlew :app:assembleRelease` or `gradlew.bat :app:assembleRelease` on Windows. The APK is written to `app/build/outputs/apk/release/`.

Release signing can be configured with a local `keystore.properties`. Keep signing keys and credentials outside version control. Without that configuration the build uses the local debug key.

## Reading sync

Open Reading → menu → Google Drive sync. Create a sync document once in a writable Drive location, then open that same document in PageTrace. Each app needs its own document permission. Export backups before pairing. Sync uses Android document access and depends on provider support. Concurrent writes are not guaranteed to converge safely. Verify a test session in both apps and Yearline before relying on sync.