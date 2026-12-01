# Contributor-preserving release integration

Verified 2026-12-01 against GitHub's public API and local candidate f510573. This is a prepared plan, not a completed main merge or PR closure.

## Open PRs

- #8: StrongTheDev, "Add option to save full item data for saved lists"; base main; head bb35c0142bda6f1c6613def8e7b9c6b63f936f1c.
- #18: buildsbyben, "Integrate saved-list details into Kotlin TEST.3"; base test/kotlin-unified; head 8b2cb63ff41c9381439909773442870ad78dfc3c.

All three original commits (49e9751, c0cd824, bb35c01) and both PR heads are ancestors of test.11. The original ShoppingItemTest.java, ShoppingListStoreTest.java and TestSharedPreferences.java match c0cd824 exactly: all 15 contributor tests are retained unchanged. The feature remains in the Kotlin implementation; it was adapted, not discarded.

## Integration sequence

1. Complete final versioned release preparation and checks, retaining the current merge ancestry. Recheck remote main and both PR heads before integration.
2. Integrate the reviewed combined candidate into main with a normal merge (or an ancestry-preserving fast-forward where appropriate). Do not squash/rebase away the original contributor commits, and do not merge the old Java PR independently over the newer Kotlin implementation.
3. Verify main contains both exact PR heads and all three contributor commits. Check GitHub's resulting PR states; an indirect merge can mark incorporated PRs merged, but do not assume it has done so. PR18 targets a test branch, so its status may need separate reconciliation.
4. If either remains open, close it as integrated only after main ancestry is confirmed, linking the integration commit/release and thanking StrongTheDev. Do not describe a manually closed PR as merged by its own merge button. No need to land a duplicate patch merely to change the badge.
5. Publish the prepared contributor thanks in GitHub notes and the compact F-Droid changelog when the release itself is authorized. Retain original commit authors; do not substitute guessed authorship or add artificial co-author trailers.

## Suggested closure text

Thanks @StrongTheDev! Your optional full-detail saved-list feature is included in the release integration at <verified-main-commit>. All three original commits and all 15 original tests are preserved, with the implementation adapted to Kotlin and additional compatibility/regression fixes. Credited in the release notes at <published-release-link>. This PR is now incorporated through that integration.

Fill links only after the actual merge/publication. Main merge, PR state changes and release publication have not been performed by this preparation.
