# Scroll-then-fade and Settings slides — test.7

Ben requested visible item feedback after the test.6 fade often finished offscreen.

- Added/reopened cards wait for the existing keyboard/focus layout path. Checked cards dismiss the keyboard and receive their own reveal path.
- Native scroll animation positions the card first, then starts the300ms fade from25% opacity. No data write or interaction waits for animation completion.
- New actions, manual scrolling, dialogs and lifecycle pauses cancel obsolete motion and restore full opacity. With Android animations disabled, reveal is immediate and there is no fade.
- Settings subpages use native outgoing/incoming Slide transitions: forward exits left/enters right; Back reverses those directions. Transitions end before rapid replacement or pause; initial rendering and state restoration do not slide. Appearance saves requiring activity recreation apply the new theme directly.
- Same testing package/key, code28/version2.4-test.7. No new runtime dependency, publication or main merge.

## Verified acceptance

92 JVM tests passed; lint zero errors/27 warnings. Preview, optimized R8 smoke and unsigned release builds passed. Unsigned release70,180 bytes (+1,560 over test.6); no new runtime dependency.

Android15 at320dp: exact preferences retained on update; temporary30-item fixture used to verify checking the first item scrolls to the completed card, then visibly fades. Screen recording also verifies new-item scroll/fade with keyboard; reopening returns to the first item. Rendered review found content padding did not reduce the keyboard-occluded viewport, so system/IME bottom insets now shrink the outer screen viewport; final new-item field bounds431–526px are above the907px keyboard edge. Focused input reveal is rescheduled when insets change.

Recorded Settings forward/back slides; navigated Money, Entry, About and Appearance and reversed during a transition without losing the unsaved budget. Optimized installed smoke verifies Settings forward/back and focused new-item visibility above keyboard. Crash log empty; original testing preferences restored byte-for-byte after fixture review; owned emulator stopped.

Regression tests use a paused frame clock and attach the window before asserting delayed motion: otherwise callbacks queued on detached views have not started when the test clock advances. They check immediate persistence, full opacity during scrolling, fade only after scroll completion, lifecycle cancellation, and direct reveal with animations disabled.

Final preview SHA256 `5f6e548638b40c2f21827cb31caa439bccbd3ca782eddbb34422f28ac1f7d405`. Development acceptance only; physical-phone feel/final animation decision remain pending. No push, main merge, tag or production publication.
