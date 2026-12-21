# Mezura

Mezura is an Android collection of tactile reading, time and habit instruments.

## Latest release

Version 1.0.26 includes the redesigned reading Sessions screen, Timber and Minimal styles, shelf refinements and the existing reading sync integration.
Download the APK from the GitHub Releases page.

## Build

Open the project in Android Studio with JDK 17 or newer and Android SDK 36.
Run `gradlew.bat :app:assembleDebug` on Windows or `./gradlew :app:assembleDebug` on Unix.
For release signing, copy `keystore.properties.example` to `keystore.properties` and provide your own keystore.
Keep signing credentials outside version control. Without a release configuration, the build uses the debug signing configuration.
