# French and Japanese localization

Adds French (`fr`, Français) and Japanese (`ja`, 日本語) to the existing native language picker and generated Android locale configuration. Each language translates all 160 translatable strings, including accessibility descriptions, saved-list dialogs, appearance settings, and validation messages. Language selection does not change currency, number formatting, or saved shopping data.

## Verification

- Unchanged parent `227f362`: all 102 unit tests pass.
- Updated suite: 105 tests pass, with no failures, errors, or skips. Debug and optimized unsigned release builds pass.
- Lint: 0 errors, 9 warnings. Debug APK signature verification and release APK alignment checks pass. Generated release locale configuration includes `fr` and `ja`.
- Translation XML: exact resource-key coverage, positional placeholder types/counts, and newline escapes checked against English.
- Regression coverage: French/Japanese selection and relaunch on the legacy preference path, preservation of shopping data and currency, device-default French/Japanese resolution, Android 13 locale selection, and reset to system default.

## Pre-release review

Translations are AI-authored and have not been reviewed by native speakers. Installed-device visual review remains pending: check main list, dialogs, all Settings pages, longer French labels, Japanese glyphs and wrapping, large font sizes, and language switching with existing saved lists. JVM resource and interaction tests do not establish visual acceptance.

No version bump, release asset replacement, tag, or release is part of this change. Speed/size optimization is a separate review.
