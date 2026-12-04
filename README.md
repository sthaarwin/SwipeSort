# SwipeSort

SwipeSort is a personal, offline-first Android photo-review app built with Kotlin and Jetpack Compose.

## Requirements

- Android Studio or a compatible Gradle setup
- JDK 17
- Android SDK platform 36
- Android 11 (API 30) or newer to run the app

## Build and install

```sh
./gradlew :app:assembleDebug
./gradlew :app:installDebug
```

The app requests photo-library access only when you choose to grant it. It reads photos locally, saves review decisions in app-private storage, and uses Android's system confirmation flow to move reviewed selections to Trash. It does not request internet access.
