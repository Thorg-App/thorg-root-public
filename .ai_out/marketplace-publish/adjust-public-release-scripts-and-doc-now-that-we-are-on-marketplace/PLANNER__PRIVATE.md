# Private Planning Context

## Analysis Summary

### Current State Observations

1. **release_to_public.sh** (root level):
   - Uses custom bash functions: `ei2`, `eai2`, `cdi`, `throw`, `echo.green`, `git.current_branch`, `are_equal`
   - Requires `vintrin_env_required` for note manipulation
   - Has AnchorPoints that should be preserved/updated
   - Contains S3-specific logic tied to AWS profile management

2. **_update_notes_post_public_release.sh** (root level):
   - Simple orchestrator - calls `_update_thorg_vault.sh` and `notes_thorg_app.full_publish_of_external_hierarchy`
   - Takes `s3_key` and `version` as parameters (will no longer need these)
   - After simplification contains only ONE call - should be inlined

3. **_update_thorg_vault.sh** (shell/scripts/release_public/):
   - Updates two note files with S3 links
   - Uses `note__overwrite_md_content` and `_note.cat_content` functions
   - Commits and pushes to thorg-vault
   - **This entire script becomes obsolete**

4. **publish_externally_to_vsc_marketplace.sh**:
   - Currently just `vsce publish` - no shebang, no error handling
   - Missing strict mode, token handling, directory context

5. **t.int.aws.s3.thorg-public-releases.md**:
   - Contains `ap.upload: anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E` in frontmatter
   - References S3 upload code being deleted - MUST be updated

### vsce CLI Insights
- `VSCE_PAT` environment variable is the standard way to pass token
- Supports `-p/--pat` flag as alternative
- Same flags as packaging: `--allow-missing-repository`, `--allow-star-activation`, `--no-dependencies`
- `--packagePath` allows publishing pre-built VSIX without rebuild

### Build Integration
- `build.gradle.kts` has `vscePackageArgs` constant with package flags
- The publish script should use matching flags for consistency
- Current flow: `build.sh` -> `npm run gradle:vscePackage` -> vsce package

### Documentation Structure
- `t.ext.how-to.install-thorg.md` transcludes `t.ext.how-to.install-thorg.latest-release.md`
- This transclusion pattern means updating latest-release.md auto-updates parent
- Previous releases kept as flat list - simple to archive

## Risk Assessment

| Risk | Mitigation |
|------|------------|
| Token not set in CI | Pre-check in release script with clear error |
| Marketplace publish failure | VSIX exists locally, can retry manually |
| Breaking existing users on S3 | Keep S3 archive, just stop adding new versions |
| Lost anchor points | Preserve or update anchor points in modified files |
| Orphaned anchor point reference | Added Phase 2b to update t.int.aws.s3.thorg-public-releases.md |
| Version mismatch after publish | Added verification step with warning (not fail) |

## Decisions Made

1. **Token Mapping:** Use `VSCE_PAT="${VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN}"` in publish script
   - Reasoning: Keeps project-specific env var naming while using vsce's expected var

2. **No Gradle Task for Publish:** Keep publish as standalone bash script
   - Reasoning: Matches existing pattern, simpler than Gradle exec task with Windows considerations

3. **Remove S3 Upload Completely:** Not keeping as optional fallback
   - Reasoning: KISS principle - manual `vsce publish --packagePath` is sufficient fallback

4. **Keep previous-releases.md:** Archive, don't delete
   - Reasoning: Users may have bookmarked old links

5. **Use --packagePath:** Accepted recommendation
   - Reasoning: Publishes exact verified artifact, no redundant rebuild

6. **Add Version Verification:** Accepted recommendation
   - Reasoning: Catches silent failures, uses warning (not fail) due to propagation delay

7. **Inline _update_notes_post_public_release.sh:** Accepted recommendation
   - Reasoning: Single command wrapper adds no value, KISS principle

8. **Phase 5 is ONE-TIME:** Documentation changes committed before first marketplace release
   - Reasoning: Not part of automated release process, manual setup step

## Implementation Order Rationale

1. **Phase 1 First (publish script):** Foundation - needed by Phase 2
2. **Phase 2 (release_to_public.sh):** Core change - depends on Phase 1
3. **Phase 2b (S3 note update):** Anchor point cleanup - depends on Phase 2
4. **Phase 3 (delete notes wrapper):** Cleanup after Phase 2
5. **Phase 4 (delete vault script):** Cleanup after Phase 3
6. **Phase 5 (documentation):** Independent, ONE-TIME before first release

Phases 1-2-2b-3-4 are sequential (dependencies).
Phase 5 is independent but should be done BEFORE first marketplace release.

## Anchor Points to Track

| File | Anchor Point | Action |
|------|--------------|--------|
| release_to_public.sh | `anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E` | Remove (S3 specific) |
| release_to_public.sh | `anchor_point.cfgB8j9PqObyw41KyMmDB5l6.E` | Keep (main entry point) |
| publish_externally_to_vsc_marketplace.sh | New | Add `anchor_point.VSC_MARKETPLACE_PUBLISH.E` |
| t.int.aws.s3.thorg-public-releases.md | `ap.upload` reference | Remove from frontmatter |

## Reviewer Feedback Addressed

### Critical Issues (ADDRESSED)

1. **Missing Anchor Point Cleanup:**
   - Added Phase 2b to update `t.int.aws.s3.thorg-public-releases.md`
   - Remove `ap.upload` from frontmatter
   - Add note explaining S3 is historical/archived

2. **Git Workflow for Documentation Unclear:**
   - Added explicit note that Phase 5 is ONE-TIME manual commit
   - Documentation changes done BEFORE first marketplace release
   - Not part of automated release process

### Recommendations Evaluated

1. **Use `--packagePath`:** ACCEPTED
   - No redundant rebuild
   - Publishes exact verified artifact
   - More deterministic

2. **Version verification:** ACCEPTED
   - Simple vsce show command
   - Warn (not fail) due to propagation delay
   - Catches silent failures

3. **Inline `_update_notes_post_public_release.sh`:** ACCEPTED
   - Single command after simplification
   - One fewer file to maintain
   - KISS principle

## Testing Notes

- vsce publish in dry-run mode? No such option exists
- Must test with real token against real marketplace
- Consider having dev test on personal publisher first if concerned
- Version verification may show mismatch temporarily due to marketplace propagation delay

## Future Considerations (Not In Scope)

1. Pre-release publishing (`--pre-release` flag)
2. Platform-specific builds (`--target` flag)
3. Changelog automation
4. GitHub release creation integration

## Review Status

- Iteration: 2
- Status: READY
- All critical issues addressed
- All recommendations evaluated and documented
