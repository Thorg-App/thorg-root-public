# Plan Review: Private Context Notes

## Files Examined

### Scripts
| File | Lines | Key Observations |
|------|-------|------------------|
| `/usr/local/workplace/mirror/thorg-root-mirror-2/release_to_public.sh` | 83 | Main release orchestrator. Uses custom bash functions: `ei2`, `eai2`, `cdi`, `throw`, `echo.green`. Has 2 anchor points. Contains S3-specific logic at lines 58-66. |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/_update_notes_post_public_release.sh` | 23 | Simple wrapper. Takes `s3_key` and `version` params. Calls `_update_thorg_vault.sh` then `notes_thorg_app.full_publish_of_external_hierarchy`. |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/shell/scripts/release_public/_update_thorg_vault.sh` | 65 | Contains note update logic AND git commit/push to vault. Functions: `_update_notes_locally`, `_push_thorg_vault`. |
| `/usr/local/workplace/mirror/thorg-root-mirror-2/source/app/thorg-vscode/publish_externally_to_vsc_marketplace.sh` | 2 | Just `vsce publish` - no shebang, no error handling, no token handling. Clearly incomplete. |

### Documentation Notes
| File | Key Content |
|------|-------------|
| `t.ext.how-to.install-thorg.md` | Main install page. Transcludes `![[t.ext.how-to.install-thorg.latest-release]]` at line 28. |
| `t.ext.how-to.install-thorg.latest-release.md` | Single line: S3 link for v0.8.0. Frontmatter preserved. |
| `t.ext.how-to.install-thorg.previous-releases.md` | List of 7 S3 links (v0.1.0 through v0.8.0). |
| `t.int.aws.s3.thorg-public-releases.md` | S3 bucket docs. Has `ap.upload: anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E` in frontmatter. |

## Anchor Point Analysis

### Found Anchor Points in release_to_public.sh
1. Line 63: `@AnchorPoint("anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E")` - S3 upload code
   - **Referenced from:** `t.int.aws.s3.thorg-public-releases.md` frontmatter (`ap.upload`)
   - **Planner's private note says:** "Remove (S3 specific)" but this is NOT in public plan
   - **Action needed:** Add to public plan - update the referencing note

2. Line 75: `@AnchorPoint("anchor_point.cfgB8j9PqObyw41KyMmDB5l6.E")` - main() function
   - **Referenced:** Only self-referential (no external notes)
   - **Action needed:** None - stays with modified code

### Proposed New Anchor Point
- `anchor_point.VSC_MARKETPLACE_PUBLISH.E` in `publish_externally_to_vsc_marketplace.sh`
- Good naming convention. Follows pattern.

## Git Workflow Deep Dive

### Current Flow (release_to_public.sh)
```
1. Pre-checks (clean git, on master, synced)
2. Version bump (server + vscode)
3. Build VSIX
4. Verify VSIX exists
5. Create branch release_${version}
6. Git commit version bump
7. Git push branch to origin
8. AWS profile setup
9. S3 upload VSIX
10. _update_notes_post_public_release.sh
    10a. _update_thorg_vault.sh
         - Update latest-release.md
         - Update previous-releases.md
         - Git commit vault changes
         - Git push vault to origin
    10b. notes_thorg_app.full_publish_of_external_hierarchy
11. Success message
```

### New Flow (per plan)
```
1. Pre-checks (clean git, on master, synced, TOKEN set)
2. Version bump (server + vscode)
3. Build VSIX
4. Verify VSIX exists
5. Create branch release_${version}
6. Git commit version bump
7. Git push branch to origin
8. Marketplace publish
9. _update_notes_post_public_release.sh
    9a. notes_thorg_app.full_publish_of_external_hierarchy
10. Success message
```

**Gap Identified:** Step 10a in current flow (vault git commit/push) is removed. This means:
- Phase 5 note changes must be committed separately
- The plan should clarify if Phase 5 is one-time (before first marketplace release) or needs to be done before each release

## Script Reference Verification

```bash
grep -r "_update_thorg_vault.sh" --include="*.sh" ${THORG_ROOT}
```
Result: Only 1 reference in `_update_notes_post_public_release.sh:18`

Deletion of `_update_thorg_vault.sh` is safe after Phase 3 removes the caller.

## vsce CLI Research

### Token Handling
- `VSCE_PAT` environment variable is standard (documented)
- `-p/--pat` flag as alternative
- Plan correctly uses VSCE_PAT mapping

### Publish Flags
From `build.gradle.kts` line 74:
```kotlin
val vscePackageArgs = listOf("package", "--allow-missing-repository", "--allow-star-activation", "--no-dependencies")
```

Plan correctly proposes matching flags for publish command.

### --packagePath Option
- Verified via web search: `vsce publish --packagePath <path>` publishes pre-built VSIX
- Avoids redundant rebuild
- More deterministic (exact VSIX that was verified)

## Bash Strict Mode Pattern Check

| Script | Line 2 | Strict Mode |
|--------|--------|-------------|
| `release_to_public.sh` | `# __enable_bash_strict_mode__` | Commented (inactive) |
| `_update_notes_post_public_release.sh` | `__enable_bash_strict_mode__` | Active |
| `_update_thorg_vault.sh` | `# __enable_bash_strict_mode__` | Commented (inactive) |

Plan's proposed script uses active strict mode, which matches `_update_notes_post_public_release.sh`. This is correct.

## Complexity Assessment

### Lines Removed
- `_update_thorg_vault.sh`: 65 lines (entire file)
- S3 upload in `release_to_public.sh`: ~10 lines (lines 58-66)
- Params in `_update_notes_post_public_release.sh`: ~5 lines

### Lines Added
- `publish_externally_to_vsc_marketplace.sh`: ~15 lines (rewrite from 2)
- Token check in `release_to_public.sh`: ~3 lines
- Marketplace publish call: ~2 lines

### Net Change
- Removed: ~80 lines
- Added: ~20 lines
- **Net reduction: ~60 lines**

This is a genuine simplification that follows PARETO - removes complexity that provided no unique value after marketplace transition.

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Token exposed in logs | Low | High | Using env vars; vsce masks PAT in output |
| Marketplace publish fails | Medium | Medium | VSIX exists locally; retry with `vsce publish -i <vsix>` |
| Wrong version published | Low | Medium | NOT fully addressed - suggest version verification |
| Old S3 links break | None | N/A | S3 archive preserved |
| Notes not updated | Medium | Low | NOT addressed - git push removed from flow |
| Orphaned anchor point | Low | Low | NOT addressed in public plan |

## Recommendations Priority

### Must Fix (Blocking)
1. Add anchor point cleanup for `t.int.aws.s3.thorg-public-releases.md`
2. Clarify Phase 5 git workflow (one-time vs per-release)

### Should Fix (Recommended)
3. Use `--packagePath` to publish pre-built VSIX
4. Add version verification step

### Could Fix (Nice to Have)
5. Inline `_update_notes_post_public_release.sh`
6. Remove duplicate token validation
