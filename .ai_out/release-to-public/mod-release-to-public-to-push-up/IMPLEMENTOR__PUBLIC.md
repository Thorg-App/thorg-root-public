# Implementor Public - mod-release-to-public-to-push-up

## What Was Done

### `snapshot_source_to_public.sh`
- Added `push_to_public()` function that pushes `main` branch and version tag to the public repository origin
- Replaced manual push instruction echo block in `main()` with a call to `push_to_public()`
- Modified `verify_preconditions()` to accept `release_*` branches in addition to `master`, since `release_to_public.sh` creates a `release_<version>` branch before calling this script

### `release_to_public.sh`
- Added `eai2 ./snapshot_source_to_public.sh` call in `main_impl()` after VS Code Marketplace publish and before notes publish

## Files Modified
- `snapshot_source_to_public.sh` - auto-push and branch check relaxation
- `release_to_public.sh` - snapshot integration into release flow

## Release Flow (After Changes)
1. Version bumps (server patch, vsix minor)
2. Build (release_light.sh, build.sh)
3. Verify VSIX exists
4. Git push version bump to `release_<version>` branch
5. Publish to VS Code Marketplace
6. **Snapshot source to public repository (NEW)** -- commits and pushes to public repo
7. Publish notes
