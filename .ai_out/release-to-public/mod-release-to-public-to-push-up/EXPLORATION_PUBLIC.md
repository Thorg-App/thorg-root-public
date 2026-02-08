# Exploration: release-to-public modifications

## Current State

### `release_to_public.sh`
- Pre-start checks (clean git, on master, synced, marketplace token set)
- Version bumps (server patch, vsix minor)
- Runs `release_light.sh` → `build.sh`
- Verifies VSIX exists
- Pushes version bump to `release_<version>` branch on origin
- Publishes to VS Code Marketplace
- Publishes notes
- Does NOT call `snapshot_source_to_public.sh`

### `snapshot_source_to_public.sh`
- Gets version from `package.json`
- Verifies on master, clean tree
- Clones/uses public repo at `~/thorg-public-repo-clone`
- Uses `git archive` with `export-ignore` to strip private content
- Commits snapshot + tags with version
- Prints manual push instructions (does NOT push automatically)

## Required Changes
1. `release_to_public.sh`: Add call to `snapshot_source_to_public.sh` in `main_impl()`
2. `snapshot_source_to_public.sh`: Replace manual push instructions with actual `git push` commands

## Key Considerations
- `snapshot_source_to_public.sh` has its own precondition checks (master branch, clean tree) which overlap with `release_to_public.sh` checks
- The snapshot should happen after the release build is done but before the version bump commit changes the working tree state (OR after the version bump since the public snapshot should include the bumped version)
- Actually, looking more carefully: the version bump commit happens AFTER build, so the snapshot should use the state at HEAD. The snapshot uses `git archive HEAD` which captures current HEAD. Since release_to_public.sh creates a new commit with the version bump, the snapshot should be called BEFORE the version bump commit to capture the released state, OR AFTER if we want the public to have the bumped version.
- Since `snapshot_source_to_public.sh` runs `git archive HEAD` from THORG_ROOT, we should call it at a point where HEAD reflects what we want public.
- Best placement: after the build succeeds and VSIX is verified, before the version bump commit. This captures the actual released state.
- Wait - the version bumps happen FIRST (lines 30-34), then release_light.sh and build.sh run. So by the time we'd call snapshot, the version is already bumped in the working tree but not committed. `git archive HEAD` uses HEAD (committed state), not working tree... BUT `--worktree-attributes` is used for .gitattributes. The actual content comes from HEAD.
- Actually looking again at the flow: version bump → release_light → build → verify vsix → git checkout -b, git add, git commit, git push. So the version bump is in the working tree but not committed until line 57-58. `git archive HEAD` would get the pre-bump state.
- Best approach: call snapshot AFTER the version bump commit (line 59), so the public repo gets the bumped version. This means calling it after the git push of the release branch.
- Actually, the simplest and most logical place is after the marketplace publish, making the public source snapshot the final step (or near-final).
