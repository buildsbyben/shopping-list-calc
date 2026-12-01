# Shopping List Calculator 2.4 — draft

**Release draft:** currency-entry repairs are in test.11. Final version/code, exact release build and production signing still need to be finalized before publication.

## What's new

- **More useful saved lists:** optionally keep prices, quantities and weight mode, or continue saving names only. Add or replace a shopping list; loaded items start unchecked.
- **Make it yours:** choose Midnight, Slate, Paper or Light, with preset or custom accent colors. Menus and dialogs now follow your appearance.
- **Simpler Settings:** dedicated pages, directional transitions and automatic saving for currency presets and entry/unit choices. Custom formatting, Appearance and budget/tax use compact, clearly scoped Save buttons. Saving keeps the current page open.
- **Faster adjustments:** tap Tax or Remaining to edit the tax rate or total budget directly.
- **Quieter shopping:** checking an item no longer scrolls you away; reopening it brings its editable row into view. No list fades.

## Fixes and polish

- Fixed the crash from canceled or rejected reorder drags.
- Fixed comma-decimal direct-price typing and decimal precision limits.
- Fixed quick-entry scaling for currencies with 0–3 decimal places and kept the cursor on the numeric amount.
- Improved keyboard visibility and preserved unsaved Settings drafts.
- Kept compact, square Save controls consistent with Add Item.

Still offline, with no accounts, ads, analytics or cloud sync. File import/export and translations are not part of this update.

## Contributor thanks

Thank you to [@StrongTheDev](https://github.com/StrongTheDev) (Agani Daniel .S) for the optional full-detail saved lists in [PR #8](https://github.com/buildsbyben/shopping-list-calc/pull/8): per-list selection, structured storage, prices, quantities, weight mode, and the original tests. The Kotlin integration in [PR #18](https://github.com/buildsbyben/shopping-list-calc/pull/18) retains all three original commits with their authorship and all 15 contributor tests unchanged. Follow-up integration work added compatibility corrections and regression coverage.

Thank you to [@midvella](https://github.com/midvella) for reporting the reorder-items crash and providing the reproduction video in [issue #21](https://github.com/buildsbyben/shopping-list-calc/issues/21). The canceled/rejected-drop fix is included in this update.

## Updating

The production release will update the existing stable app using its established signing key. The separate TEST app and its data remain separate. Do not uninstall to upgrade.

F-Droid availability follows its own build and indexing process; a GitHub release does not mean it is already available in F-Droid.
