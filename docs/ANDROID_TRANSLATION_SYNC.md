# Android translation sync

This repository keeps Android UI resources consolidated to one file per locale:

- `app/src/main/res/values/strings.xml` — English source strings
- `app/src/main/res/values-vi/strings.xml` — Vietnamese translations
- `app/src/main/res/values-ru/strings.xml` — Russian translations

## Sync after an upstream update

From the repository root, run:

```bash
python scripts/sync_android_translations.py --dry-run
python scripts/sync_android_translations.py
```

The script fetches `main` from the known upstream repository
(`Avaneesh-Inamdar/Stream-Tube-Desktop`) without switching or merging branches.
It reads Android `string`, `plurals`, and `string-array` resources from the
upstream locale folders and consolidates them into the local locale files.

Behavior:

- English keys are refreshed from upstream, including changed English wording.
- Existing Vietnamese and Russian translations are preserved.
- New English keys are copied into the Vietnamese file as English fallback text.
  The script lists these keys so they can be translated in that one file.
- New Russian resources are appended without overwriting existing Russian text.
- Old keys are not automatically deleted, to avoid breaking local code or overlays.
- It does not merge application code, modify Git branches, touch GitHub Actions,
  run Gradle, commit, push, or publish an APK.

Review the diff after running the script, translate the reported Vietnamese keys,
then build and test the Android app separately.

You can test against a previously fetched upstream ref without network access:

```bash
python scripts/sync_android_translations.py --upstream-ref FETCH_HEAD --dry-run
```
