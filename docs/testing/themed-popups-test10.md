# Square Save controls and themed native popups — test.10

- Remove the Save controls' corner radius. Keep compact dimensions, touch target, placement and save-in-place behavior from test.9.
- Keep the native PopupMenu and existing actions. A palette-specific context overlay supplies its background and text colors for Midnight, Slate, Paper and Light.
- Extend the existing shared dialog presentation path: selected background, readable text/hints, accent actions/check controls and themed editor selection/cursor (supported platform APIs). Apply colors to native choice-list rows as they attach/recycle, not only the initial visible hierarchy.
- All existing edit/save/load/delete callbacks and persistence semantics remain unchanged. Test.10/code31 uses the same testing package/certificate; no production metadata or dependency changes.

## Acceptance — 2026-12-01

96 existing JVM tests passed, zero failures; lint zero errors/27 warnings. Final Preview and optimized R8 smoke builds passed. Installed Android15/320dp review covered overflow backgrounds/text in all four themes with a custom purple accent; Slate Edit List and saved-list menu; Paper clear/delete confirmation and Save current list with checkbox/radio/input controls; square Save styling. Native dialog background insets are preserved (verified final Paper confirmation). Optimized installed saved-list and keyboard-open budget dialogs render correctly; Cancel preserves values. Preview preferences restored byte-for-byte; crash buffer empty; owned emulator stopped.

Preview SHA256: `4ab21943e2c8b28972961350f12df06e6f7cd023d5b55e390ca86ad044b82f42`. No push, main merge or public release.
