# Issue 21: rejected reorder drop

Reported by [@midvella](https://github.com/midvella) in [issue #21](https://github.com/buildsbyben/shopping-list-calc/issues/21), including a reproduction video. Credit is for the bug report, not authorship of the fix.

## Reproduction and cause

Baseline source `9b912d2b9aea38c6c0fbfe6f32dae3974119e718`, Android 15/API35 x86_64 emulator. Add two rows, choose Reorder items, long-press a row and drop onto the summary/header above the list. Baseline crashes with `java.util.ConcurrentModificationException` in `ViewGroup.dispatchDragEvent` while processing ACTION_DRAG_ENDED.

The rejected-drop handler synchronously restored the drag-aware row while Android iterated its interested-child set. This mutated that set. The fix marks completion immediately but posts hierarchy restoration after dispatch. It checks the staged collection and marker parent so a Save/Cancel/rebuild cannot restore stale rows. A rejected drop restores the original staged index rather than leaving the visual order at the abandoned marker position.

No storage, calculation, dependency, production identity or stable version changes.

## Regression proof (2026-12-01)

Two new Robolectric tests dispatch actual ViewGroup drag events rather than merely changing the staged collection. Both fail on the unchanged source with the same ConcurrentModificationException; both pass with the fix. Tests cover duplicate-row identity/original position after rejection and leaving reorder mode before queued cleanup. Full suite: 50 tests, zero failures/errors/skips. Lint: zero errors, 10 pre-existing warnings. Debug and optimized r8Smoke builds passed.

Laptop emulator acceptance:

- Baseline crash reproduced and stack captured.
- In-place local debug update retained the seeded cart and settings.
- Repeated rejected header drops do not crash; all rows return.
- Valid bottom-to-top reorders retain duplicate-name prices/identity.
- Save persists the new order; Cancel retains the previous order; reopening retains saved data.
- Thirty-row list remains intact; lower and upper edge scrolling exercised (upper scroll exposed earlier unaffected rows).
- Optimized r8Smoke APK passed add/rejected-drop/Save smoke.
- Exact separate phone-test APK passed install/add/rejected-drop/Save/reopen and long-list upper-edge checks. Its checksum matched after laptop transfer.

Phone acceptance remains pending. No stable release, production signing, F-Droid submission, merge or public issue reply was performed.

## Phone build identity

Ben reports his existing second app as `2.2-kotlin-test.1`. TEST.1 was absent from the current public release listing, and its private signing key was not available in the connected credential store. Do not instruct uninstalling an old TEST app or assume upgrade compatibility. TEST.3's published certificate differs from this environment's debug certificate; that alone does not establish TEST.1's certificate.

A debug packaging override creates `io.github.buildsbyben.shoppinglistcalc.issue21`, label **Shopping Calc Issue 21**, version `2.3-issue21-test.1`/code21. It uses the same fixed source but installs beside production and `.dev`, with empty isolated data. It does not contain experimental saved-list details. Production Gradle settings remain unchanged.

The override uses Android Components finalizeDsl to set debug applicationIdSuffix `.issue21`, versionNameSuffix `-issue21-test.1`, and replace debug resource directories with a test-only directory containing an app_name string. Build with the same wrapper and an external init script; do not duplicate app_name in the same resource source set. Retain the init script/resource and checksums with the private build receipt. This is a development build, not a stable update or proof of production upgrade acceptance.
