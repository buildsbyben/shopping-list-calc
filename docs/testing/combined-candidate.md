# Combined candidate (unreleased)

Working test version: **2.4-test.1**, version code **22**. Final production version/scope is not yet approved; production metadata remains 2.3/code21 until release preparation.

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
