# Full-page Settings — unreleased 2.4-test.3

Preview code24 keeps the existing testing application ID and signing identity. No production version change or public release.

## Structure

Settings keeps editable Budget and tax first, followed by these destinations:

1. Money & currency: currency and custom number formatting.
2. Item entry & units: price entry, new-item focus, weight unit.
3. Appearance: theme, live sample, accent presets/RGB/hex and Reset inline, not in a modal.
4. About: version and project/support links.

Each page has a title and Back to Settings. Editable pages have Save; read-only About does not. Android Back follows the same route (IME Back first dismisses the keyboard). Root Save commits Budget/tax and returns to the list. Subpage Save commits only that page and returns to Settings; Back discards that page's edits. Root budget/tax drafts remain intact across page changes and appearance-triggered recreation. Money Save reformats the budget draft without committing its amount. Returning from Money without saving restores the previous draft and format, including a cleared budget.

## Implementation and regressions

Native Activity/View navigation reuses form instances during a visit, with Bundle snapshots for selected page, drafts and the page-entry cancellation state. Configuration recreation preserves the active page and even incomplete/invalid hex drafts. Appearance edits use an inline native editor; no navigation library or new runtime dependency.

Keyboard inset space belongs to the outer page container, not padding inside the ScrollView; re-request focused EditText visibility after inset changes. Visual review caught the latter approach leaving the hex field behind the IME even though Save remained reachable. Verify the field itself is visible, not just action buttons.

81 JVM tests pass, zero failures/errors/skips. Android lint: zero errors, 18 warnings. Preview, R8 smoke and unsigned release builds pass. Optimized unsigned APK: 65,076 bytes (+2,644 versus themes-only 62,432).

Installed API35 preview checks: update retains exact preferences before launch; root/menu order; full Money/Entry/Appearance/About pages; Android/header Back; scoped entry save; Money cancel with an edited budget; Appearance Save/recreation preserving an uncommitted budget; root Save committing that budget; rotation retaining Money page; 320dp narrow-screen keyboard/hex visibility; light/Paper and Slate screenshots reviewed. Optimized APK verifies Appearance Save/recreation, Money Android Back, and saved theme after force-stop/restart. Final crash log empty. Emulator size/rotation settings restored and emulator stopped.

Exact preview APK SHA256: `fb350bef0ebaa13ba40be2a4b03782ea484a56a5efd1e4c8fbb64898a559a167`. Development build of the committed source, not a production reproducibility claim. Previous dark-mode emulator taskbar tint limitation remains documented in themes.md; physical-phone review is pending. No main merge/tag/public release/F-Droid submission.
