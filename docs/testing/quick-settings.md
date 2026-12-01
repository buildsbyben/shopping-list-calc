# Quick budget/tax editors and lightweight motion — unreleased test.5

Preview code26 retains the existing testing package and signing identity.

- Tap Remaining (label or amount) to edit the total spending budget. Tap Tax to edit the percentage applied to subtotal. Both show edit indicators and accessibility button semantics with current values.
- Compact native dialogs offer Save/Cancel, decimal input, currency decoration for budget, and explain zero/blank behavior. Budget is direct amount entry regardless of item quick-cents preference. Reject negative, malformed and non-finite/out-of-Float-range values rather than silently changing settings. Tax accepts decimal dot or comma.
- Save persists settings and immediately recalculates totals without rewriting items or templates. Cancel/Back/outside dismissal leaves saved settings alone. Dialog drafts survive configuration recreation. Settings pages remain available.
- A 120ms opacity settle affects only the newly added, checked or reopened item. No animations run on startup or ordinary list restoration, no layout animation or delayed mutations, and no external dependency. Android animator-duration scale zero disables it. Rebuild/pause cancels ongoing motion and restores full opacity.

## Verified acceptance

89 JVM tests passed; lint zero errors/21 warnings; preview, R8 smoke and unsigned release builds passed. Optimized unsigned APK is 68,628 bytes, +2,280 bytes over test.4, with no new dependency.

Installed Android15/320dp review: exact preferences retained across upgrade; budget/tax dialogs visually reviewed in Paper and Slate with keyboard; 48dp fields and aligned summary metrics; direct currency entry, immediate recalculation, Save/Cancel, rotation draft retention, observed add/check actions and unchanged unrelated preference fields. Existing rapid-entry and API23 animation-disabled regression tests pass. Optimized UI independently verifies budget175/tax6.5 Save, Cancel and reopening after force-stop/restart, plus Add. Final crash log empty; owned emulator stopped and temporary rotation/animation settings restored.

For optimized builds, use actual dialogs to verify persistence: the non-debuggable R8 app intentionally rejects `run-as`. Wait for stable dialog/keyboard geometry and assert each screen before the next coordinate action; never accept a stale UIAutomator XML file after a null-root dump. Keep device cleanup separate from acceptance commands so a failed assertion cannot accidentally shut down a still-needed emulator.

Final preview SHA256: `cca333bfa0af637a42c82ac8e0fc5f91760d495f6cc612c52e382ddc394e9e86`. Same testing package/certificate, version2.4-test.5/code26. Physical-phone review remains pending. No production publication, tag, main merge or push.

## test.6 stronger-fade trial

At Ben’s request, removed the pencil glyphs without changing click/accessibility behavior. Trial fades now last300ms and start at25% opacity (previously120ms/65%). Only added/checked/reopened item cards animate; no startup/global transitions. Final animation choice remains open for phone review.

89 tests pass; lint0 errors21 warnings; preview/unsigned-release builds pass. Android15/320dp exact-data upgrade, rendered pencil-free summary and both shortcut dialogs verified. A short single-item fixture and screen recording show the checked-card fade visibly progressing from dim to full opacity; original test preferences restored byte-for-byte afterward. Emulator stopped, crash log empty. Unsigned release68,620 bytes (8 bytes smaller than test.5). Same testing identity/key, code27; no push/merge/publication.
