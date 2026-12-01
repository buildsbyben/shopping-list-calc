# Final candidate audit — 2026-12-01

## Current follow-up: currency fixes verified in test.11

The two defects below are repaired in **2.4-test.11/code32**. Integrated tests exercise actual EditText input connections on an English/US configuration, including comma typing, paste, fraction limits, quick-entry precision0–3, touch positioning and Backspace with a trailing symbol. All100 Debug and100 Release-configuration tests pass.

Installed Android15 checks confirm Euro `12,345` stops at `12,34`; restart preserves€12,34. Quick-entry `1234` gives1234 /123.4 /12.34 /1.234 at precision0/1/2/3. Backspace gives123 /12.3 /1.23 /0.123. Three-decimal restart and suffix-symbol deletion pass. The initial tap now positions the caret after Android finishes touch selection. Original emulator preferences were restored byte-for-byte.

Tester APK SHA256: `8fa830cdb10c785963ff2deafee8ba42262f5d59a35299fb897ad803f0f23a21`. Same established preview certificate/package; no uninstall needed. See [repair acceptance](../../testing/currency-entry-test11.md).

Preview and optimized R8 builds pass; lint has0 errors/29 warnings. A fresh non-debuggable optimized install also passes Euro direct-entry and Yen quick-entry/deletion checks.

**Ready for tester review, not published.** Final production version/code, exact-source reproducibility/signature-copy checks and production upgrade verification remain release-stage work. The earlier clean-clone reproducibility result below describes test.10 source, not the repaired source. Draft GitHub/F-Droid notes now include these fixes; public store copy/screenshots remain unchanged.

## Original test.10 verdict: hold publication for two currency-entry defects

The agreed feature set is implemented in **2.4-test.10**, but it is **not yet release-ready**. Expanded installed typing checks uncovered two correctness defects outside the USD path. No application code, version, tag, public release or production signing was changed during this audit.

## Exact subject

- Application source: `4e8f5b298644b71428594556debbc49c33522993`.
- Delivered tester: `io.github.buildsbyben.shoppinglistcalc.issue21`, version2.4-test.10/code31.
- Delivered APK SHA256: `4ab21943e2c8b28972961350f12df06e6f7cd023d5b55e390ca86ad044b82f42`.
- The tester has no embedded revision. Its non-META-INF payload matches the Preview built from a fresh standalone clone of the exact commit byte-for-byte.

## Feature checklist

| Intended work | Result |
| --- | --- |
| Optional saved prices, quantities and weight mode; names-only compatibility | Present; fresh regression suites pass. Contributor ancestry retained. |
| Canceled/rejected reorder crash repair; staged Save/Cancel | Present; fresh drag-dispatch regressions pass. |
| Four themes, custom accents and preview | Present; rendered screenshot set refreshed. |
| Themed overflow, edit/saved-list/confirmation and budget dialogs | Present; installed test.10 visual checks and optimized smoke passed in preceding acceptance. |
| Dedicated Settings pages with forward/back slides | Present; unchanged in this audit. |
| Automatic preset/entry/unit saves; scoped custom/Appearance/budget saves | Present; fresh draft/cancel/rotation tests pass. |
| Compact square Save controls in the requested locations | Present; fresh screenshots show exact tester. |
| Save stays on the current page and preserves unrelated drafts | Fresh recreation/save/back regression passes; installed acceptance recorded for test.9/10. |
| Tax/Remaining quick editors without pencil icons | Present; fresh tests and previous optimized installed checks pass. |
| No list fades or completed-item autoscroll; reopen to editable row | Present; fresh motion/focus regressions pass. |
| Direct price select-and-replace and fraction limit | USD path passes, but comma-decimal typing fails; see blockers. |
| No new network feature, accounts, analytics or cloud sync | Manifest retains no requested permissions; backup remains disabled. |
| JSON file import/export and translations | Deliberately deferred, not missing accepted scope. |

## Release blockers reproduced on the delivered tester

### 1. Comma-decimal direct entry drops the separator

- Currency: Euro. Mode: Direct amount entry. Named item initially priced0.
- Tap the price and type `12,34` using actual key input.
- Expected:12.34, shown as€12,34.
- Actual input:`1234`; subtotal€1.234,00 (1234.00).
- Cause: the native numeric key listener is installed independently of the user-selected currency separator. Parser/filter helper tests do not exercise that keyboard path.
- Required fix/check: make the accepted input characters follow the selected format; test actual comma typing/paste, US-device locale with Euro/custom formats, focus replacement, precision limits and persisted amounts.

### 2. Quick entry hardcodes a two-decimal scale

- Yen/zero decimals, quick entry, type`1234`: expected¥1,234; actual¥0.
- Custom three decimals, quick entry, type`1234`: expected1.234; observed100,203.040 in the installed sequence.
- `formatMoneyAsCents()` formats every update using`cents / 100.0`, regardless of the selected precision. Generated digits are fed into the next key update, compounding the error for three decimals.
- Required fix/check: use the selected fraction count consistently in formatting/parsing. Cover0,1,2,3 decimals with per-key input, paste, deletion and restart persistence.

Both paths existed in the earlier Kotlin activity history; they are not evidence that the new color styling broke prices. They still warrant correction before releasing a currency-supporting app. The96-test suite covers format helpers and the USD editor but missed these actual typing sequences.

## Fresh build and packaging evidence

- Two fresh independent standalone clones, same committed source and pinned JDK17/Gradle8.10.2/AGP8.7.3/Kotlin2.1.21/SDK35 toolchain.
- CloneA clean tasks: Debug tests96/96 and Release-configuration tests96/96, no failures/errors/skips; lint0 errors/27 warnings; Preview, optimized R8 smoke and unsigned release builds succeed.
- CloneB clean unsigned release build succeeds.
- After both builds fully completed, unsigned APKs match byte-for-byte:72,064 bytes, SHA256`bca1f357ce33f84fdfb06af86f054e3ad345665c523a6aff91741f4052584f28`.
- Both embedded revisions are the exact audited commit.
- Verified external alignment tool hash against the repository procedure; its normalization leaves both APKs byte-identical. Android4-byte alignment check passes.
- Public v2.3 certificate matches F-Droid AllowedAPKSigningKeys:`01d815e4f55f81f61ace0b29164d957fefc5293cf862c1637f2f215c751cedd3`.
- Production-key signing, signature-copy reproduction and installed production upgrade were **not** performed. Those must use the final versioned commit after fixes, not this interim2.3/code21 build.

## Release preparation still required

1. Review the corrected test.11 currency-entry tester and its follow-up acceptance below.
2. Approve final version/code (production metadata currently remains2.3/code21; the next release needs a higher code).
3. Apply the reviewed README/store-description changes and approved screenshot replacements. Existing public copy still says saved lists are names-only and the UI is dark-only.
4. Place the approved F-Droid changelog under the final version-code filename and finalize GitHub notes. Draft text is not a published update.
5. Commit the exact final code/metadata; repeat clean provenance/build checks, production-key signing and both signature-copy alignment paths; verify a data-preserving production upgrade.
6. Only then approve the exact release revision/artifact for tagging/publishing. F-Droid build/index availability remains separate.

## Prepared materials

- `GITHUB_RELEASE_DRAFT.md`: concise feature/fix summary and upgrade notes.
- `FDROID_CHANGELOG_DRAFT.txt`:460 characters, within500-character budget.
- `FDROID_DESCRIPTION_DRAFT.txt` and `README_UPDATE_DRAFT.md`: corrected next-release descriptions.
- Four unedited840×1680 emulator screenshots: Light/blue shopping, Slate/purple shopping, Paper Settings, and Appearance. All shopping content is synthetic. These are drafts until the corrected final candidate is reviewed.

## Sources

- [Current GitHub stable release](https://github.com/buildsbyben/shopping-list-calc/releases/tag/v2.3), checked2026-12-01.
- [F-Droid metadata](https://gitlab.com/fdroid/fdroiddata/-/blob/master/metadata/io.github.buildsbyben.shoppinglistcalc.yml), checked2026-12-01; lists2.3/code21 and the accepted certificate.
- Repository release procedure and `docs/testing/` acceptance records; fresh clean-build XML reports and installed emulator typing evidence retained privately.

## Cleanup

The temporary audit/screenshot fixture was restored byte-for-byte to the emulator's original preferences. No audit price or palette changes remain in that test installation. The owned emulator was stopped. Public README/Fastlane metadata and screenshots were not replaced; all proposed release materials are kept together under this draft directory.

## Contributor credit and PR integration

Ben requested explicit StrongTheDev credit and closure of the two open feature PRs with this release. Verified both PR heads and all three original contributor commits remain ancestors of test.11; all15 original tests and their shared-preferences helper are unchanged. GitHub/F-Droid drafts now name the contributor. See [the integration plan](PR_INTEGRATION_PLAN.md) for preserving ancestry and checking both PR states after main integration. No PR was closed or merged during this preparation.
