Phone Physics — Android Studio project
1. Open this folder in Android Studio (JDK 17, Android SDK 35).
2. Sync Gradle; install any SDK components requested.
3. Build > Build APK(s). The debug APK is under app/build/outputs/apk/debug/.
4. Install on your own Android phone. Choose mode and press Запустить.
The side arrow and Android Back return to the menu. Actual system icons are not moved: the app shows copies of up to 30 launchable app icons in its own Activity. Android wallpaper is requested through FLAG_SHOW_WALLPAPER; if the phone does not display it, choose an image manually. No network, overlay, accessibility, boot, or storage permissions are requested. Source is not compiled or tested on Android in this environment.
