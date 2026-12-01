 <img src="docs/screenshots/Shopping List Calculator.png" alt="Shopping list Calculator Cover Photo">

# Shopping List Calculator

Shopping List Calculator is a small, offline Android app for planning a grocery run
and keeping a running total while you shop. Add the items you need, set a
budget and tax rate, then fill in prices and quantities as items go into your
cart.

It is designed for people who want a focused shopping tool without an account,
ads, cloud sync, or a long list of unnecessary features.

<a href="https://github.com/buildsbyben/shopping-list-calc/releases">Download the APK</a>

## What it does

- Builds a shopping list you can drag to reorder, with edge scrolling for longer lists.
- Saves named list templates you can load, overwrite, rename, edit, or delete.
- Optionally saves prices, quantities and weight mode alongside item names.
- Loads saved lists by adding to the current list or replacing it.
- Tracks item prices and quantities, including weight-based prices per pound,
  kilogram, ounce, or gram.
- Keeps a live subtotal, sales tax, total, and remaining budget.
- Offers US dollar, euro, British pound, Japanese yen, and custom currency formats,
  including symbol placement, decimal places, and separators.
- Supports direct price entry or quick cents entry, where digits shift into the
  fractional amount as you type.
- Lets new items start at the name or price field, with Enter/Next after a price
  to add another item.
- Keeps completed items compact and easy to reopen and edit.
- Clears trip values while keeping item names, or deletes the current list.
- Offers Midnight, Slate, Paper and Light themes with preset or custom accents.
- Uses dedicated Settings pages and quick Tax/Remaining editors.
- Works offline without an account, ads, analytics, or cloud sync.

### Saved lists

Open **Saved lists** from the menu to save, load or edit a reusable list. By default, saved lists contain item names only. Enable **Include prices and quantities** to also retain prices, quantities and weight mode. Weight units remain a global setting; checked status is never stored in saved lists.

**Add to current** appends the saved items without changing existing items. **Replace current** replaces the current list. Loaded items always start unchecked. Names-only templates start with quantity 1 and no price; detailed lists restore their stored values.

The saved-list editor changes names. To update prices or quantities, load the list, edit its current items, then overwrite the saved list. Editing or deleting a saved list does not change the current shopping list.


## Screenshots

<p align="center">
  <img src="docs/screenshots/2.4/01-light-shopping.png" alt="Light theme with blue accent and weighted items" width="240">
  <img src="docs/screenshots/2.4/02-slate-shopping.png" alt="Slate theme with purple accent" width="240">
</p>
<p align="center">
  <img src="docs/screenshots/2.4/03-paper-settings.png" alt="Paper theme with compact budget and tax settings" width="240">
  <img src="docs/screenshots/2.4/04-appearance.png" alt="Appearance preview with custom accent choices" width="240">
</p>

## Privacy and data

Shopping List Calculator works offline.

- It does not require an account or collect personal information.
- It has no internet permission, analytics, ads, or third-party app dependencies.
- Your current list, saved templates, budget, tax rate, and entry/format settings
  stay on the device.
- Android backup is disabled for the app. Uninstalling the app removes its local data.

## Install

Download Shopping List Calculator from
[F-Droid](https://f-droid.org/packages/io.github.buildsbyben.shoppinglistcalc).

You can also build the app from source or install a release APK you trust.
<a href="https://github.com/buildsbyben/shopping-list-calc/releases">Download the APK</a>

Because Android requires an APK to be signed, an app installed from a different
source or signed with a different key may need to be uninstalled before Android
will accept it as an update. Make a separate note of any information you want to keep before uninstalling;
the app does not currently provide an export feature.

## Build from source

This is a standard Android Gradle project. It has no third-party app
dependencies.

### Requirements

- JDK 17 or newer
- Android SDK Platform 35
- `ANDROID_HOME` set to the Android SDK directory

### Debug build

```bash
./gradlew assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Release build

Release signing material is intentionally not stored in this repository. To build
an unsigned release, leave the signing environment variables unset and run:

```bash
./gradlew assembleRelease
```

The release APK is written to:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

For distributable releases, sign the canonical unsigned APK with the established
release key using `apksigner`, following the [reproducible release procedure](docs/fdroid-reproducible-release.md).
Do not use Gradle's directly signed output for F-Droid reproduction. Never commit signing material.
Debug builds use the `.dev` package suffix and can coexist with the release app.

### Optimized release testing

Release builds enable R8 code optimization and resource shrinking using Android's
standard optimized rules. Kotlin runtime code is bundled locally; unused code is
removed at build time. No runtime library downloads are required.

```bash
./gradlew assembleRelease testDebugUnitTest testReleaseUnitTest lint
./gradlew assembleR8Smoke
```

`app/build/outputs/apk/r8Smoke/app-r8Smoke.apk` uses the release optimization
settings, a debug signing key, package suffix `.r8test`, and version suffix
`-r8-test`. It installs separately from both the release and ordinary debug app;
it does not access their saved data. It is for testing, not distribution.

Robolectric tests run JVM classes, not the optimized APK's DEX. Before merging,
test the R8 smoke APK on Android: launch both screens, edit/save/reopen settings,
switch currencies with edited and cleared budgets, check custom symbol placement
and blank/space grouping separators, try all four weight units and entry modes,
and add/edit/save/load shopping lists. Close and reopen the app to verify data
persists. A separate package does not prove an in-place upgrade of existing data.
Keep the merge pending until device testing is complete. Retain release R8
mapping files from `app/build/outputs/mapping/release/` with release artifacts
for crash diagnosis; do not commit generated build output.

## F-Droid listing maintenance

F-Droid listing text and images live in `fastlane/metadata/android/en-US/`:

- `short_description.txt` and `full_description.txt`: summary and feature list.
- `changelogs/<versionCode>.txt`: release-specific “What's new” text.
- `images/phoneScreenshots/`: numbered listing screenshots, in display order.
- `images/featureGraphic.png`: 1024 × 500 cover banner for supported F-Droid clients.

README screenshots are separate files in `docs/screenshots/`; update both sets
when refreshing the app screenshots.

Version 2.3 uses version code 21 and `changelogs/21.txt`. For future releases,
assign a new version name and an unused, increasing version code in
`app/build.gradle`, then add a matching changelog. Keep published changelogs
unchanged. Listing updates become available through F-Droid's release processing,
not simply by pushing a branch.

## Project details

- Android package: `io.github.buildsbyben.shoppinglistcalc`
- Minimum Android version: Android 6.0 (API 23)
- License: [MIT](LICENSE)

## Contributing

Bug reports, feature ideas, and small improvements are welcome through
[GitHub Issues](https://github.com/buildsbyben/shopping-list-calc/issues).
