# Combined candidate (unreleased)

Initial combined test version: **2.4-test.1**, version code **22**. Final production version/scope is not yet approved; production metadata remains 2.3/code21 until release preparation.

Current extension: [2.4-test.3 — full-page Settings](settings-pages.md), including [themes and accents](themes.md), still unreleased.

## Included

- Optional saved-list prices, quantities and weight mode from PR18/PR8, preserving contributor ancestry.
- Issue21 canceled/rejected drag cleanup repair and its regression tests.
- Existing stable packaging/alignment and Kotlin behavior remain intact.

## Not included

JSON file import/export is explicitly deferred. Internal structured JSON storage is part of saved-list details, not a file-transfer feature. No cloud or network feature is added.

## Repeatable testing app

Build `./gradlew assemblePreview` with the pinned toolchain. Preview uses `io.github.buildsbyben.shoppinglistcalc.issue21` deliberately: it updates the latest Issue21 testing app instead of installing a fourth app. Its label is now **Shopping Calc TEST**. Retain the same original development signing key for every distributed preview; a newly generated debug key on another machine is NOT compatible. Check the signer against the previous delivered APK before sharing an update. Do not uninstall/clear data to get around a mismatch. Increase preview version codes for subsequent candidates.

This does not update the older `.dev` TEST.1/TEST.3 app or the official application. Its data remains separate. Older test versions cannot safely read detailed saved lists; do not downgrade after using the feature.

Save with **Include prices and quantities** enabled to preserve details. Both loading actions restore unchecked items. Names-only lists remain supported. The saved-list editor changes names; edit numeric values by loading the list, editing current items, then saving over it. Weight unit remains global.

## Release hold

Keep this candidate unreleased while additional changes are considered. Do not merge to main, publish a release/tag, or ship production assets without Ben's approval of a final revision. Unit/emulator checks do not replace Ben's final phone acceptance or the reproducible-production-release procedure.

## Verification — 2026-12-01

Application source merge `1ebe3dfd47f3bb5f1ca04a87142dcbd06a5bd2d1` retains both `e7ba0d5` (drag fix) and `8b2cb63` (saved details), including the original contributor commits.

- Fresh combined suite: **74 tests passed**, zero failures/errors/skips. Lint: zero errors, 10 existing warnings.
- Preview, optimized R8 smoke and unsigned release build tasks passed. The unsigned release build is a compilation/packaging check only, not an approved production artifact.
- Exact preview APK SHA256: `f22b3b9814cfbddbefac2a2d6c77a0b0bb3d9c7878e214d8f310a4a578eeb5c5`.
- Same signing certificate as the previous Issue21 phone build. API35 emulator in-place upgrade succeeded without clearing/uninstalling; cart, old saved template, budget and weight-unit setting retained exactly.
- Native UI: detailed save, Add and Replace, unchecked restoration, weighted/fractional quantities, duplicate-name prices, punctuation, correct totals, restart persistence and old names-only template passed.
- Actual rejected header drop, valid reorder Save and Cancel passed; duplicate item values remained associated correctly. Crash log empty.
- Optimized APK installed and passed rejected-drop and detailed save/replace smoke. Rendered preview screenshot inspected. Task emulator shut down.

Long-list scrolling and broader editor/currency scenarios have earlier component evidence but were not rerun exhaustively on this combined candidate. Phone acceptance and final release checks remain outstanding. No tag, public APK release, main merge, or F-Droid submission was performed.
