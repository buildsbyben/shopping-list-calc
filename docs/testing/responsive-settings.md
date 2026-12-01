# Responsive Settings — unreleased 2.4-test.4

Preview code25 keeps the existing testing package and certificate. Production metadata is unchanged.

- Budget inserts the selected currency symbol during editing, including custom suffix symbols. It preserves incomplete decimals and caret position rather than rounding/regrouping on each keystroke. A blank or symbol-only input remains blank. Existing Save formatting and numeric parsing are unchanged.
- Appearance begins with a bordered, labeled live color preview containing its Save/Back guidance. Theme and Accent color follow vertically.
- Preset accents remain visible. Custom color expands hex, RGB sliders, help and Reset; it starts collapsed. Expansion and drafts survive configuration recreation. Save reveals a hidden invalid hex field rather than leaving an invisible error.
- No new runtime dependencies, storage schema, network access, production release or main-branch merge.

## Verified acceptance

83 JVM tests passed; lint zero errors/21 warnings. Preview, optimized R8 smoke and unsigned release builds passed. Unsigned release is 66,348 bytes (1,272 bytes above test.3).

API35 emulator at 320dp: exact preference preservation across in-place test.3 → test.4 update; live $150 before Save; bordered collapsed layout visually reviewed in Slate and Paper; custom hex visible above keyboard; Back cancels appearance without losing the budget draft; Appearance Save/recreation preserves that draft; expanded controls and budget survive rotation; root Save persists the amount. Optimized installed smoke independently passed live budget, disclosure and scoped Save. Crash log empty. Emulator resolution/rotation restored and owned emulator stopped.

Preview SHA256: `7a717c29eb962a9ff96acf7fa93831ee0b3c6fdd544254e90f0d5b1ca1d211c7`. This is development-test acceptance, not production reproducibility or physical-phone acceptance. No push, main merge, tag or public release.
