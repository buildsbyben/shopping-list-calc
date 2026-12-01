# Theme and accent candidate — unreleased

The modal description below records the initial themes candidate. In **2.4-test.3**, Appearance is a full page with scoped Save/Back; see [Settings pages](settings-pages.md).

Preview **2.4-test.2**, code23, extends the combined saved-details/Issue21 candidate. Same preview package and signing identity; no production version bump, tag, main merge or release.

## Behavior

Settings → Appearance → Theme and accent offers:

- Midnight: pure black, existing surface palette.
- Slate: soft blue-gray dark surfaces.
- Paper: warm off-white.
- Light: clean white.

Six accent presets, RGB sliders and a six-digit hex field support any opaque RGB color. The preview uses the selected surfaces and color. Buttons retain the exact chosen accent and choose contrasting black/white text; accent text/icons use a contrast-adjusted shade where necessary. Primary text/surfaces remain theme-controlled. Over-budget status retains its warning color rather than adopting the accent.

Use colors stages the selection in Settings; Save commits it. Cancel in the picker discards its draft. Back out of Settings without saving discards the staged choice. Opening/using the picker does not rebuild Settings or disturb unsaved budget/currency edits. Reset restores Midnight/light-blue in the draft, not immediately in preferences. Main refreshes its theme on return after Save. Lists, stored prices, selected currency and weight units are independent of appearance.

Uses native Android controls and framework themes; no runtime library, network permission, images, fonts or translation service added. Stable/default appearance remains Midnight with the existing light blue accent.

## Checks

- Existing saved-details/drag suite plus four appearance tests: 78 total. Contrast test samples 864 theme/RGB combinations and verifies normal/secondary text, accent text and button foregrounds at ≥4.5:1 on the relevant surfaces. Modern Android startup/focus regression exercises both dark and light activities after decor initialization. Persistence test preserves list preference payloads. Picker test exercises Cancel, malformed hex rejection, Save and an unsaved edited budget.
- Installed preview review covers all theme selection paths, exact custom hex, main list/settings/dialog contexts, narrow-screen keyboard and scroll, data-preserving update and retained saved-details/drag actions.
- Compare optimized unsigned APKs for size; debug APK size is not the production footprint. Final signed release still requires the existing release procedure and explicit approval.

File import/export and language translations remain outside this candidate.

## Final acceptance — 2026-12-01

78 tests pass (0 failures/errors/skips), lint 0 errors/19 warnings (10 prior warnings plus 9 text-localization warnings). Preview, optimized R8 smoke and unsigned release builds pass. Exact preview APK SHA256: `1c310e1fcf5c5bba626f1a08306ef10c03d8e6114fe05ef2118af04978a4bb58`. Optimized unsigned APK is 62,432 bytes versus 53,968 for the prior combined candidate: +8,464 bytes; compare unsigned to unsigned, not debug to release.

The exact preview installed over the existing test app without clearing data. Native UI review exercised all four palettes, custom purple and white accents, persistence/restart, reset, cancellation, narrow-screen keyboard, Settings, picker, main list and dialogs. Final APK passed saved-details Replace and rejected-drop Save; optimized APK passed picker/Save/Main recreation. Final crash log empty; emulator stopped.

A startup failure during system-bar development was corrected by applying bars after screen creation and obtaining the insets controller through the decor view, plus on-focus refresh; the modern Android regression now covers both activities. Do not access PhoneWindow.insetsController before decor exists. Framework style attributes must respect minSdk/resource qualifiers; newer behavior here uses runtime guards.

API35 emulator limitation: its three-button taskbar rendered dim icons in dark themes despite reporting `mTaskbarNavButtonDarkIntensity=0.0` (light icons) and `mOnTaskbarBackgroundNavButtonColorOverride=1.0`. App controls, text, status bar and light-theme system navigation were visually reviewed. Confirm dark system navigation on the physical phone; do not claim that taskbar rendering is fixed by this app. No phone acceptance or production release claimed.
