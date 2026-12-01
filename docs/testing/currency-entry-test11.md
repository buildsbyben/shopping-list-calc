# Currency-entry repair — test.11

The test.10 release audit found that the native numeric key listener dropped Euro's comma on an English/US device, and the quick-entry formatter divided by 100 regardless of the selected precision.

- Direct-price editors now accept digits, the selected format's decimal/grouping characters and its currency symbol. The numeric/decimal keyboard, select-all-on-focus behavior and existing fraction-limit filter remain in place. No device locale is used to choose the currency.
- Quick entry scales by the selected 0–3 fractional digits. Existing stored values and total calculations are unchanged.
- Quick-price taps and programmatic focus put the caret after the last digit, including when tapping inside the initial zeros. Android positions the selection during touch handling, so ACTION_UP schedules the final caret placement after that handling; a click callback alone was insufficient on the emulator.
- After quick formatting, the caret stays before a trailing symbol so Backspace removes an amount digit rather than repeatedly restoring the symbol.
- Four integrated regressions use the real EditText input connection, committing one character at a time and exercising deletion/paste. All four fail on the unchanged audited source with the observed wrong amounts/separator loss. This extends helper-only format tests and the USD-focused editor checks.
- Preview version 2.4-test.11/code32; same package/key. Production metadata and publication remain unchanged.

## Acceptance — 2026-12-01

- 100 Debug and100 Release-configuration tests pass, no failures/errors/skips. Includes dispatched touch-up with queued Android UI work drained before input.
- Installed Android15 emulator: `1234` produces1234 /123.4 /12.34 /1.234 for quick precision0–3; Backspace produces123 /12.3 /1.23 /0.123. Prefix and trailing KWD symbol paths pass. Three-decimal restart preserves0.123.
- Euro direct entry on US locale accepts comma, rejects a third fractional digit (`12,345` remains`12,34`), persists12.34 after restart, and retains numeric keyboard. Rendered UI inspected.
- Upgrade install uses the established tester certificate (`82b520c0110f82b810374326a037e1fbe9b2d687c91469e353bddf9a6137a9fe`); preferences were compared unchanged across upgrade. Final test fixture restored exactly (SHA256`d32dc45eb9f5ef8d0d9410178ac5c67efe04f99b196d4004ee7b5f3239c31ef4`).
- APK SHA256`8fa830cdb10c785963ff2deafee8ba42262f5d59a35299fb897ad803f0f23a21`.
- No runtime dependencies, production metadata, public release or signing-key changes.

- Preview and optimized R8 builds succeed. The combined verification process was interrupted after tests; rerunning lint/optimized packaging completed successfully. Lint:0 errors,29 warnings (two additional generic touch-accessibility warnings: the new listener returns false, leaving native EditText click/accessibility handling intact; the click callback is also retained).
- Fresh non-debuggable optimized install: actual Euro `12,345` stops at12,34; switching through Settings to Yen/quick entry yields¥1,234, Backspace¥123. Temporary optimized package removed afterward; original preview installation/data retained and owned emulator stopped.
- GitHub and456-character F-Droid draft notes updated. The earlier exact-source reproducibility evidence describes test.10; final production versioned source still needs its own reproducibility/signing/upgrade gate. No release was published.
