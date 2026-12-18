# Android localization maintenance

The Android app uses Android resource qualifiers for interface languages.

## Layout

- `Android/StreamTube-Android/app/src/main/res/values/`: upstream English defaults. Keep this directory aligned with the author's English resources.
- `values-ru/`: Russian translations; preserve them.
- `values-vi/`: Vietnamese translations. Add new Vietnamese resource files here rather than translating the default English resources in place.
- `res/xml/locales_config.xml`: list every app language offered in Android's per-app language settings.

## Updating from upstream

1. Fetch/rebase the author's latest `main` into this fork/feature branch first.
2. Resolve upstream changes in `values/` by keeping the author's English defaults.
3. Reapply or merge only the corresponding resource entries into `values-vi/`; do not copy Vietnamese text into `values/`.
4. Keep resource names identical across language directories. Android then selects the correct language without changing app logic.
5. Build the Android app and check the language switcher on an English, Russian and Vietnamese device locale.

## Kotlin/Compose strings

Compose strings written directly as Kotlin literals do not automatically use Android translations. New UI text must use `stringResource(R.string.<name>)` (or `Context.getString` outside composables), with matching English and Vietnamese resource entries. Avoid changing playback, networking, download or data logic as part of translation-only changes.

Do not translate dynamic YouTube content such as video titles, channel names, descriptions or user comments. Keep technical names and brand names such as SponsorBlock, DeArrow, Media3 and YouTube unchanged.

## Scope

This resource split establishes correct language selection for the existing navigation and settings-category resources. Hard-coded Compose labels and messages are migrated screen by screen; do not claim the app is fully translated until the remaining UI literals have been audited and moved into resources.


## Keeping future upstream updates low-maintenance

The one-time Kotlin migration is unavoidable for strings that are currently hard-coded: Android cannot translate a Kotlin literal through resource qualifiers. After a visible string is moved to a resource, its wording and translations live in XML and do not need Kotlin edits for later translation corrections.

For future upstream updates:

1. Rebase/merge the author's code first; do not translate upstream Kotlin literals inline.
2. Run `python3 scripts/check_android_localization.py` to find English resource keys that do not yet have Vietnamese counterparts.
3. Run `python3 scripts/check_android_hardcoded_strings.py --base <upstream-or-target-branch>` to detect newly added UI literals in changed Kotlin files. The check is intentionally scoped to newly added lines so existing untranslated legacy strings can be migrated incrementally without blocking every build.
4. Add new resource keys to the English default and Vietnamese files, then replace only the corresponding UI literal with a resource lookup.
5. Keep the check in CI. A failure means a newly added visible string should be moved to resources; it does not mean every Kotlin string is user-facing.

This does not make all localization independent of Kotlin: a brand-new UI element still needs a resource lookup in code. It does prevent repeated migration of already-localized strings and makes newly introduced hard-coded UI text visible during every upstream update.
