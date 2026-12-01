# Compact Settings saves — test.9

- Move Save budget & tax into the section heading's trailing edge.
- Move the page Save control to the top navigation row, alongside Back to Settings, leaving the page title on its own line. Appearance and custom-format saves share this placement.
- Use smaller mixed-case12sp labels and a32dp rounded colored surface within a48dp-high touch target.
- Saving stays on the current page. Appearance changes recreate the activity to apply the palette, retaining the page, scroll position, custom-color disclosure and unrelated drafts. Each successful save establishes a new cancel baseline: Back discards only subsequent unsaved edits.
- Preview code30/version2.4-test.9; production metadata unchanged. No new dependencies or release publication.

## Acceptance — 2026-12-01

96 JVM tests passed, zero failures; lint zero errors/27 warnings. Final Preview and R8 smoke builds passed. Android15/320dp rendered review covered compact root/Appearance controls in dark and light themes. Installed checks confirmed budget Save stays on Settings; Appearance Save stays on Appearance after both color and theme changes, retains custom disclosure and scrolled position, and subsequent Back cancels only unsaved edits. Final padding-adjusted APK reviewed in light theme and save-in-place rechecked. Optimized installed save-in-place smoke passed; crash buffer empty. Preview preferences restored byte-for-byte and owned emulator stopped.

Preview SHA256: `7e79fb6ee35a1043575437bc355a708944c1a4e8732c9f3f22bd41a93489fbf7`. Same test certificate/package as test.8; no uninstall needed. Still unreleased.
