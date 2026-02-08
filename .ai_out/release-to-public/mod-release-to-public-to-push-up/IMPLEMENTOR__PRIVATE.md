# Implementor Private - mod-release-to-public-to-push-up

## Plan

**Goal**: Modify two bash scripts so that `snapshot_source_to_public.sh` pushes automatically and is called from `release_to_public.sh`.

**Steps**:
1. [x] In `snapshot_source_to_public.sh`: Add `push_to_public()` function that does `git push origin main` and `git push origin <version>`
2. [x] In `snapshot_source_to_public.sh`: Replace manual push echo instructions in `main()` with call to `push_to_public()`
3. [x] In `snapshot_source_to_public.sh`: Allow `release_*` branches in `verify_preconditions()` branch check
4. [x] In `release_to_public.sh`: Add `eai2 ./snapshot_source_to_public.sh` after marketplace publish, before notes publish
5. [x] Write PRIVATE and PUBLIC documentation

## Current State
All steps completed. Both scripts modified as specified.

## Decisions
- Placed `push_to_public()` function between `_get_version()` and `main()` to keep it near its caller while following the existing pattern of defining helpers before main.
- The branch check uses `release_*` (glob pattern in bash `[[ ]]` context) which matches any branch starting with `release_`.
