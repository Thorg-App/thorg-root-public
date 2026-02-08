# Plan Review: VS Code Marketplace Publishing

## Executive Summary

The plan is well-structured and achieves the core goal of replacing S3 uploads with VS Code Marketplace publishing while simplifying the release process. The approach aligns with PARETO (removes unnecessary per-release note updates) and KISS (eliminates scripts that are no longer needed). There are two gaps that need addressing before implementation: anchor point handling and clarification of the git workflow for documentation changes.

## Critical Issues (BLOCKERS)

### 1. Missing Anchor Point Cleanup for S3 Upload Code

- **Issue:** The plan removes the S3 upload code containing `@AnchorPoint("anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E")` at line 63 of `release_to_public.sh`. This anchor point is referenced from `dendron_notes/thorg-vault/t.int.aws.s3.thorg-public-releases.md` (frontmatter line 8: `ap.upload: anchor_point.aTuClTRTrfM46F4tzz1xVWpK.E`).
- **Impact:** Deleting code with anchor points without updating the referencing note creates orphaned references. Per CLAUDE.md: "Keep exact same ID when moving/modifying code (only delete when code is fully removed)".
- **Recommendation:** Add a step to Phase 2 or create Phase 2b: Update `t.int.aws.s3.thorg-public-releases.md` to remove the `ap.upload` frontmatter entry, or add a note that the S3 upload functionality has been replaced by marketplace publishing.

### 2. Git Workflow for Documentation Changes Unclear

- **Issue:** The current `_update_notes_post_public_release.sh` calls `_update_thorg_vault.sh` which commits and pushes vault changes to origin (lines 44-53 of `_update_thorg_vault.sh`). The simplified version removes this entirely. Meanwhile, Phase 5 requires documentation note updates.
- **Impact:** Documentation updates from Phase 5 will remain local unless manually committed. The `notes_thorg_app.full_publish_of_external_hierarchy` call publishes notes but does not commit them to git.
- **Recommendation:** Clarify one of:
  - (a) Phase 5 documentation changes are a ONE-TIME commit done BEFORE the first marketplace release, OR
  - (b) Add explicit instructions that vault changes must be committed/pushed manually before running release script

## Major Concerns

### 3. No Version Verification After Marketplace Publish

- **Concern:** The plan lacks verification that the correct version was published to the marketplace.
- **Why:** `vsce publish` could succeed but with incorrect metadata. Unlike S3 where the filename includes the version, marketplace publish relies on package.json.
- **Suggestion:** Add optional verification step: `vsce show thorgapp.thorg-vscode --json | jq .versions[0].version` and compare against local package.json version.

### 4. Consider Using `--packagePath` for Publish

- **Concern:** The plan proposes bare `vsce publish` which rebuilds the extension, but `release_to_public.sh` already builds the VSIX via `./build_install.sh`.
- **Why:** Using `vsce publish --packagePath ${vsix_file}` would:
  - Skip redundant rebuild
  - Ensure the exact VSIX that was built and verified is published
  - Align with the existing verification step that checks VSIX file exists (line 44)
- **Suggestion:** Update Phase 1 to use:
  ```bash
  eai2 vsce publish --packagePath "${vsix_file:?}" --allow-missing-repository --allow-star-activation --no-dependencies
  ```
  This requires passing `vsix_file` to the publish script or determining it within the script.

## Simplification Opportunities (PARETO)

### 5. Consider Inlining `_update_notes_post_public_release.sh`

- **Current approach:** Plan keeps `_update_notes_post_public_release.sh` with only a single call to `notes_thorg_app.full_publish_of_external_hierarchy`.
- **Simpler alternative:** Inline this single command directly in `release_to_public.sh`.
- **Value:** One fewer script file. The wrapper adds no value when it contains a single command.

### 6. Token Validation Redundancy

- **Current approach:** Plan proposes checking `VSCODE_MARKETPLACE_THORG_PUBLISH_TOKEN` in both `release_to_public.sh` AND `publish_externally_to_vsc_marketplace.sh`.
- **Simpler alternative:** Check only in `release_to_public.sh` (fail-fast at entry point).
- **Value:** DRY principle - single point of validation. However, if `publish_externally_to_vsc_marketplace.sh` might be called standalone in the future, keeping both checks is acceptable.

## Minor Suggestions

### 7. Success Message Formatting

- **Current:** `"Released to VS Code Marketplace: https://..."`
- **Suggested:** `"Released to VS Code Marketplace: version=[${version}], url=[https://marketplace.visualstudio.com/items?itemName=thorgapp.thorg-vscode]"` for consistency with the bracketed value logging pattern in CLAUDE.md.

### 8. Phase 5 Could Be a Separate Commit

Phase 5 (documentation updates) could be committed separately before the script changes, ensuring the notes are correct when the first marketplace release happens. This reduces risk of partial state.

### 9. Bash Strict Mode Consistency

The proposed `publish_externally_to_vsc_marketplace.sh` shows `__enable_bash_strict_mode__` which is correct based on `_update_notes_post_public_release.sh`. Ensure this is actually a callable function in the project's bash environment (appears to be based on other scripts).

## Strengths

1. **Clear phased approach:** Each phase has explicit dependencies, making implementation order clear and rollback straightforward.
2. **Preserves S3 archive:** Smart decision to keep historical S3 links rather than breaking existing references.
3. **Token security handled correctly:** Using environment variables and `VSCE_PAT` mapping is the standard secure approach.
4. **Comprehensive file inventory:** The summary table clearly lists all files affected with phases.
5. **Rollback strategy documented:** Manual `vsce publish -i` fallback is practical and sufficient.
6. **Acceptance criteria are measurable:** Each criterion can be objectively verified.
7. **Genuine simplification:** Net reduction of ~60 lines of bash code. Eliminating per-release note updates reduces release friction.
8. **Build flags consistency:** Using same flags as `vscePackageArgs` in `build.gradle.kts` is good for consistency.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

### Required Changes Before Implementation

1. **Address anchor point cleanup** (Critical Issue #1): Add step to update `t.int.aws.s3.thorg-public-releases.md` to remove or document the deprecated `ap.upload` reference.
2. **Clarify git workflow for Phase 5** (Critical Issue #2): State explicitly whether documentation changes are a one-time manual commit or need to happen before each release.

### Recommended But Not Blocking

- Use `--packagePath` to publish the pre-built VSIX rather than rebuilding (Major Concern #4)
- Add version verification step after marketplace publish (Major Concern #3)
- Evaluate inlining `_update_notes_post_public_release.sh` (Simplification #5)

---

## Final Review

### Overall Verdict: APPROVED

The planner has thoroughly addressed all critical issues and recommendations from the initial review. The plan is now ready for implementation.

### Checklist of Items Verified

#### Critical Issues (BLOCKERS) - ALL RESOLVED

| Item | Status | How Addressed |
|------|--------|---------------|
| Anchor point cleanup for `t.int.aws.s3.thorg-public-releases.md` | RESOLVED | Phase 2b added: removes `ap.upload` from frontmatter, adds historical note explaining S3 upload replaced by marketplace publishing |
| Git workflow for documentation clarified | RESOLVED | Phase 5 header explicitly states: "ONE-TIME manual commit BEFORE the first marketplace release" - not part of automated release process |

#### Recommendations - ALL ACCEPTED AND IMPLEMENTED

| Recommendation | Status | How Addressed |
|----------------|--------|---------------|
| Use `--packagePath` for publish | IMPLEMENTED | Phase 1 uses `vsce publish --packagePath "${vsix_file:?}"` - eliminates redundant rebuild, publishes exact verified artifact |
| Version verification after publish | IMPLEMENTED | Phase 1 adds verification using `vsce show` to compare published vs local version, warns (not fails) on mismatch |
| Inline `_update_notes_post_public_release.sh` | IMPLEMENTED | Phase 2 inlines the single command directly, Phase 3 deletes the wrapper script |
| Success message with bracketed values | IMPLEMENTED | Output now uses `version=[${version}], url=[...]` format per CLAUDE.md logging guidelines |

#### Structural Improvements

- **Rationale documented**: Section added (lines 446-469) explaining why each recommendation was accepted
- **Acceptance criteria updated**: Now includes anchor point removal (item 10) and version verification (item 11)
- **Phase dependencies clear**: Each phase explicitly states its dependencies

### Remaining Concerns

**None blocking.**

Minor observation: The plan retains dual token validation (in both `release_to_public.sh` and `publish_externally_to_vsc_marketplace.sh`). This is acceptable since the publish script may be called standalone in the future and early failure with clear error messages is valuable.

### Signal

**READY FOR IMPLEMENTATION**

The plan is well-structured, addresses all concerns, and provides a clear path from current S3-based releases to VS Code Marketplace publishing. The phased approach allows for incremental verification and straightforward rollback if needed.
