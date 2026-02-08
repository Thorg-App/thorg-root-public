# DRY_FIXER Private Notes

## Design Decision: FakeNoteNameIndex API

Chose a lambda-based primary constructor `(suspend (String) -> List<Note>)` plus a convenience `Map` constructor. This gives maximum flexibility:

- WikiLinkResolverModelImplTest: Uses the `Map` constructor directly (simplest case)
- NewNoteInSearchEligibilityCheckerTest: Uses lambda via `fakeIndexWithExistingNames` helper
- IsNoteEligibleForCreationLogicTest: Uses lambda via two helpers (`fakeIndexWithExistingNames` and `fakeIndexWithVaultAwareNotes`)

The lambda approach avoids having to anticipate every possible mode (Set, Map with Vaults, etc.) in the shared class.

## Placement Decision

Placed in `thorgCoreTestTools/src/jvmMain` because:
1. `NoteNameIndex` is JVM-only (lives in `thorgCore/src/jvmMain`)
2. `FakeVault` precedent exists in `thorgCoreTestTools/src/commonMain/mocks/`
3. `thorgCoreTestTools` already depends on `thorgCore` via `implementation(project(":thorgCore"))`

## What I did NOT extract

The `fakeIndexWithExistingNames` helper is duplicated in 2 test files. Per PARETO, at ~8 lines each and only 2 copies, the ROI of extracting it is too low. If a third copy appears, it should be extracted to `thorgCoreTestTools`.

## buildLibs pre-existing failure

The `buildLibs` task fails due to `asgardGit` SSH key integration test (`NonMobileDefaultSSHKeyKeyPathProviderUnixyIntegTest`) which requires SSH keys not present in the environment. This is a known pre-existing issue confirmed by the IMPLEMENTOR's PUBLIC notes.
