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

## CI and releases

GitHub Actions builds and runs unit tests for pull requests and pushes to `main`, and uploads a short-lived debug APK artifact. To publish an installable release, push a version tag such as `v1.0.0`; after verification succeeds, the workflow builds a signed APK and creates a GitHub Release with generated notes.

Release signing uses a persistent private key. Before creating a version tag, configure these repository Actions secrets in **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded contents of your release `.jks` keystore.
- `ANDROID_KEYSTORE_PASSWORD`: Keystore password (locally stored at `~/.config/swipesort/release/upload-key-password` in this environment).
- `ANDROID_KEY_ALIAS`: `swipesort-release`.
- `ANDROID_KEY_PASSWORD`: Signing key password (the same value as the keystore password).

The keystore is locally stored at `~/.config/swipesort/release/upload-key.jks`. To prepare the base64 value locally, run `base64 -w 0 ~/.config/swipesort/release/upload-key.jks` and paste its output directly into the `ANDROID_KEYSTORE_BASE64` Actions secret. Read the password from `~/.config/swipesort/release/upload-key-password` and enter it directly in both password secrets. Do not share these values in chat or commit them.

After configuring the secrets, create and push a version tag to publish a release:

```sh
git tag v1.0.0
git push origin v1.0.0
```

Keep the keystore and passwords private and backed up securely. The `.jks` and `.keystore` file extensions are ignored by Git. Losing the signing key prevents installing future releases as updates over an existing installation. Release `versionCode` increments automatically with each workflow run; `versionName` comes from the tag.
