# List feedback, direct prices and scoped settings — test.8

## Behavior

- Remove list fades and the completed-item reveal. Checking persists/moves the item immediately without following it to the bottom; reopening retains the existing focus/keyboard reveal to the editable row. Adding still reveals the new editor, without fading. Keep Settings forward/reverse slides and Android animation-off support.
- Direct prices select the existing amount on first focus. An input filter rejects insertions/replacements/pastes exceeding the selected currency's fractional precision (0–3), while permitting deletion and partial decimals. Quick-cents entry and calculation/storage semantics are unchanged.
- Currency presets and entry/unit radio choices persist immediately. Show Save format only for custom formatting; retain explicit Appearance save. Replace the ambiguous Settings-header Save with a Save budget & tax button inside that section.
- Automatic saves update the Back snapshot without committing budget/tax drafts. Draft restoration suppresses persistence listeners; custom/appearance cancellation and rotation remain supported.
- Preview code29/version2.4-test.8; same testing identity and signing certificate. No production release metadata change, new dependency, push or publication.

## Acceptance (2026-12-01)

Unchanged parent: 92 JVM tests passed. Candidate: 95 tests passed, zero failures/skips; lint zero errors/27 warnings. Preview and optimized R8 smoke builds passed.

Installed Android15 review at320dp: in-place test.7 upgrade preserved preference bytes exactly. Temporary30-item fixture: tap $0.00 and type12.345 produces12.34; checking keeps next item at the current viewport; reopening from the bottom brings the first item's focused editor above the keyboard. Currency preset persisted without Save; custom Back retained the last saved preset; entry choice saved immediately. Rendered Settings root, currency, custom and Appearance reviewed. Directional Settings transitions retained unchanged.

Optimized installed smoke: typing9.876 yields9.87; Money navigation renders the simplified preset page. Crash buffer empty. Preview fixture restored byte-for-byte. Optimized build is non-debuggable, so its smoke check uses existing UI, not run-as fixtures.

Preview APK SHA256: `30a4620e484d0245c8e85328702de40772852214f7fab9dfff4b2e1817deeb61`.
Physical-phone feel is pending Ben's review; still unreleased.
