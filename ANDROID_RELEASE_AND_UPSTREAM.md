# Android release and upstream maintenance

This fork keeps the author's Android app as the source of truth for application behavior. The fork-specific layer is limited to Vietnamese resources, localization-safe UI string lookups, and narrowly scoped fixes that are reviewed separately.

## Before the first release

1. Keep the English resources in `res/values/` aligned with upstream and the Vietnamese resources in `res/values-vi/`.
2. Keep Russian resources and the author's existing language-selection behavior intact. Do not add a second language picker.
3. Run the resource parity and hard-coded UI string checks, the deterministic Android unit tests, the Android Debug/Release builds, and the Windows build/tests.
4. Test on a real device: launch, change app language to Vietnamese and English, verify restart/persistence, browse Home/Search/Subscriptions/Library/History/Channels/Playlists, open a video, test portrait and fullscreen controls, comments/live chat, downloads, account sign-in/out, and settings. Verify that dynamic YouTube titles, channel names, descriptions, and comments remain untouched.
5. Confirm the release signing key is the same key used by any previously distributed APK. Never generate a replacement key for an upgrade; Android will reject an update signed by a different key.
6. Only create a release tag after all checks and device tests pass. The tag must match `versionName` exactly: `android-v<versionName>`.

## When the author publishes an update

Do not merge upstream directly into the release branch or overwrite the fork's localization work.

1. Fetch the author's repository and inspect new commits/releases:
   ```bash
   git remote add upstream https://github.com/Avaneesh-Inamdar/Stream-Tube-Desktop.git # once
   git fetch upstream --tags
   git log --oneline --decorate HEAD..upstream/main
   git diff --stat HEAD...upstream/main
   ```
2. Create a dedicated update branch from the fork's current integration branch:
   ```bash
   git switch main
   git pull --ff-only origin main
   git switch -c sync/upstream-<version-or-date>
   git merge --no-ff upstream/main
   ```
   If the localization PR is not merged yet, use its feature branch as the starting point instead of `main`.
3. Resolve conflicts by keeping upstream Kotlin/business logic as the baseline. Preserve the fork's resource split and Vietnamese translations. Never resolve a conflict by replacing an entire resource directory; reconcile resource keys file by file.
4. Inspect upstream changes to `values/`, `values-ru/`, Kotlin UI, manifest, Gradle configuration, app version, permissions, and updater behavior. For each new user-visible string, add matching English and Vietnamese resources and use a resource lookup. Do not translate dynamic YouTube data or brand names.
5. Run:
   ```bash
   python3 scripts/check_android_localization.py
   python3 scripts/check_android_hardcoded_strings.py --base upstream/main
   cd Android/StreamTube-Android
   ./gradlew testDebugUnitTest --no-daemon
   ./gradlew assembleDebug --no-daemon
   ./gradlew assembleRelease --no-daemon
   ```
   The hard-coded-string checker is a heuristic; review the diff manually as well.
6. Install the debug APK and perform the device smoke tests listed above. Check upgrade installation over the previous release, especially app data, language preference, downloads, and signature compatibility.
7. Open a PR from the update branch to the fork's integration branch. Review the complete diff and CI results. Do not auto-merge or auto-publish.
8. After approval, merge the PR. For a public APK release, verify versionCode is greater than the previously distributed build, versionName/tag match, signing key is unchanged, and the release workflow verifies the signature and publishes checksums/provenance.

## Release workflow

- Pull requests run localization checks, the Android unit tests that do not require live YouTube access, and a Debug APK build. Live YouTube integration tests are intentionally excluded from routine CI because YouTube/network availability is not deterministic. The Debug APK is a test artifact, not a release.
- Pushing an `android-v*` tag runs `.github/workflows/android-release.yml`. It checks that the tag matches `versionName`, calls the Android workflow to test and build a signed Release APK, verifies the APK signature, and prepares a draft GitHub release with SHA-256 checksums and build provenance. It does not publish the release; a maintainer must review and publish it manually. The desktop release workflow builds Windows only; Linux is not part of this fork's build or test pipeline.
- Release signing secrets required by the workflow: `ANDROID_KEYSTORE_BASE64`, `ANDROID_STORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`.
- Keep the keystore and passwords backed up securely outside GitHub. Never commit the keystore, passwords, or generated private key to the repository.
- Do not reuse or overwrite an existing release tag. Increment versionCode for every separately distributed APK so Android can install it as an update.
