# Android translation sync

All Android UI translations are maintained in one resource file per locale:

- `Android/StreamTube-Android/app/src/main/res/values/strings.xml` — English source strings
- `Android/StreamTube-Android/app/src/main/res/values-vi/strings.xml` — Vietnamese translations
- `Android/StreamTube-Android/app/src/main/res/values-ru/strings.xml` — Russian translations

## Run the sync entirely on GitHub

GitHub only allows the manual `workflow_dispatch` button for workflows present on the repository's default branch. This project keeps `main` untouched, so the sync workflow is instead triggered by a small commit on the localization branch.

1. Open `.github/translation-sync.trigger` on branch `feature/android-vietnamese-localization`.
2. Edit the text (for example, change the date or add a counter) and commit directly to that branch.
3. Open the repository's **Actions** tab and watch **Sync Android translations**.
4. When it finishes, review the generated pull request titled **Sync upstream Android translations**.
5. Translate any new Vietnamese fallback keys in `values-vi/strings.xml`, then merge the PR when ready.

The workflow runs only when the trigger file changes. It does not run for ordinary app commits.

## What the workflow does

- Fetches the upstream repository `Avaneesh-Inamdar/Stream-Tube-Desktop` main branch.
- Consolidates upstream `string`, `plurals`, and `string-array` resources into one file per locale.
- Refreshes English source strings from upstream.
- Preserves existing Vietnamese and Russian translations.
- Adds missing Vietnamese keys with English fallback text and lists them in the workflow run summary.
- Creates or updates a review PR against `feature/android-vietnamese-localization`.

It does not merge upstream application code, modify `main`, run a release workflow, or publish an APK. Review and merge the generated PR yourself.

## Local alternative

If you prefer running the script locally:

```bash
python scripts/sync_android_translations.py --dry-run
python scripts/sync_android_translations.py
```
