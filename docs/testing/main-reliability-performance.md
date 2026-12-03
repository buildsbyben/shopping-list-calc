# Main reliability and performance fixes

Base: a76e087 (French/Japanese main merge). No schema, permission, runtime dependency, language, version or production-signing changes.

## Changes

- Bulk names editing matches existing rows by exact name and occurrence. New/renamed names receive defaults; an inserted line cannot steal the next product's price. Rename a row in its normal item field to retain its details. Identical duplicates cannot be distinguished by a names-only editor.
- Reject overflowing price/weight entry. Preserve finite parsing fallbacks; clearing an amount still clears it. Settings rejects non-finite/Float-overflow budget and tax values, using existing translated errors.
- Invalid item serialization preserves the prior complete snapshot instead of silently dropping rows. This intentionally corrects the previous skip-invalid-item behavior; valid JSON and preference keys are unchanged.
- Keep initial cards through first resume. Later resumes still reload settings and items.
- Coalesce typed item edits over 250 ms; totals remain immediate. Flush on pause, state save and destruction; structural actions save immediately and cancel the pending callback. Abrupt termination before the debounce deadline without lifecycle callbacks can lose the latest unsaved keystrokes (no durability guarantee is made for force-stop/power loss).
- Avoid redundant drag-placeholder detach/attach; retain real position changes.
- Reuse a synchronized formatter per immutable currency format, retaining bounded precision, half-up rounding and locale-independent output.
- Pin existing CI action versions to immutable revisions and add the official Gradle 8.10.2 distribution checksum. No dependency upgrades.

## Verification

Baseline evidence was retained from the unchanged parent: 105 passing tests and six successful bug-characterization probes. Fixed regressions cover price reassignment, duplicate occurrences/renames, numeric overflow, clearing amounts, initial lifecycle, Settings refresh, coalesced/forced persistence, unchanged drag positions and real movement. Existing tests that read persisted text edits now advance through the deliberate save window; direct totals and structural-save expectations remain immediate.

Final build/test/device results are recorded below after verification. No device speedup or production-upgrade equivalence is inferred from JVM checks.

### Verified 2026-12-03

- 117 tests passed; zero failures/errors/skips. Debug, optimized smoke and unsigned release builds passed; lint zero errors/nine existing warnings. Optimized APK signature and unsigned release alignment checks passed.
- Unsigned release size 149,224 bytes versus baseline 148,044 (+1,180 bytes, about 0.8%). This is reliability/performance work, not a size-reduction claim.
- Android 15 / API35 emulator, optimized `.r8test` APK: entered prices and names, background/reopen and process restart retained values; bulk insertion retained existing prices; actual drag Save/reopen, Cancel and rejected outside drop remained responsive; crash buffer empty. This is a bounded smoke check, not full long-list/device-speed or production-upgrade acceptance.
- Native screenshot retrieval was denied by the existing file-transfer path policy; pixel-level visual review remains unverified. No policy changes. Task-owned emulator stopped.
- APK SHA256: `6f4a76eb9dbde42e0397d785fc3775b94d3052cf55b611e955354f0af69c5839` (156,876 bytes). Built from the reviewed working tree; provenance metadata predates its review commit. Not a release artifact.
