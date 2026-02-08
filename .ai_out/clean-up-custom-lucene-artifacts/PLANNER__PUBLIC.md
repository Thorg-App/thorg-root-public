# Implementation Plan: Clean Up Custom Lucene Build Artifacts

## Overview

This plan details the cleanup of custom Lucene 7.3.0 build infrastructure after successful migration to official Apache Lucene 9.12.3. The cleanup removes build scripts, git submodule, documentation, and all references.

## Execution Strategy

The cleanup is organized into **4 phases**, executed sequentially with commits after each phase. This approach:
- Enables easy rollback at any point
- Creates clear git history
- Allows verification between phases
- Minimizes risk through incremental changes

---

## Phase 1: Remove Script References

**Goal**: Remove all calls to custom Lucene build script and update related comments.

**Why First**: Safest to remove references before removing the actual files. Scripts will gracefully skip missing files.

### Files to Modify

#### 1.1 Remove Build Script Calls

| File | Line(s) | Action |
|------|---------|--------|
| `source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh` | 20 | Delete: `eai "${THORG_KOTLIN_MP_ROOT:?}"/_build_lucene_and_publish_to_local_if_not_there.sh` |
| `source/libraries/kotlin-mp/nuclear_clean_build.sh` | 43 | Delete: `eai2 ./_build_lucene_and_publish_to_local_if_not_there.sh` |
| `source/libraries/kotlin-mp/build.sh` | 6 | Delete: `eai2_capture_out ./_build_lucene_and_publish_to_local_if_not_there.sh` |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.sh` | 1-6 | Delete function `_build_and_publish_lucene_if_its_not_in_local_maven` and its call on line 6 |
| `clean.sh` | 11-12 | Delete lucene cleaning section (both lines) |

**Implementation Details**:

- **jenkins_execute_sanity_check.sh**: Simply remove line 20
- **nuclear_clean_build.sh**: Remove line 43 (between gradle wrapper and gradle compile)
- **build.sh**: Remove line 6 (keep the other two eai2_capture_out calls)
- **thorgServer/build.sh**: Remove lines 1-6, keep only the main function
- **clean.sh**: Remove the lucene cleaning echo and execute_the_script_in_its_dir call

#### 1.2 Update Comments

| File | Line(s) | Current | Replacement |
|------|---------|---------|-------------|
| `source/app/thorg-vscode/copy_thorg_server_to_vsc_from_original_THORG_ROOT.sh` | 7 | "submodule usage of lucene at this time" | "historical build complexities (now resolved)" |
| `shell/scripts/_verify_and_set_java_env_variables.sh` | 21 | "To build lucene 7.3.0 we need to use java8." | "Historically needed Java 8 for custom Lucene 7.3.0 build (no longer needed)." |

**Note**: Keep Java 8 check in place (lines 24-26) as it may be needed for other purposes.

### Verification Steps

```bash
# Verify files were modified correctly
git diff

# Try building (should work without Lucene build script)
cd source/libraries/kotlin-mp
./build.sh
```

### Commit

```bash
git add -A
git commit -m "Remove calls to custom Lucene build script

The project now uses official Apache Lucene 9.12.3 from Maven Central.
Removed all calls to _build_lucene_and_publish_to_local_if_not_there.sh
and updated comments referencing the old custom build.

Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

---

## Phase 2: Remove Git Submodule

**Goal**: Completely remove the lucene git submodule from the repository.

**Why Second**: After references are removed, safely remove the submodule using proper git procedures.

### Git Operations

Execute these commands in sequence:

```bash
# 1. Remove submodule entry from .gitmodules (automated)
git config -f .gitmodules --remove-section submodule.submodules/lucene

# 2. Deinitialize the submodule
git submodule deinit -f submodules/lucene

# 3. Remove from git index and working tree
git rm -f submodules/lucene

# 4. Clean up any remnants (if directory still exists)
rm -rf submodules/lucene
rm -rf .git/modules/submodules/lucene

# 5. Stage .gitmodules changes
git add .gitmodules
```

### Files Modified
- `.gitmodules` - Remove `[submodule "submodules/lucene"]` section
- `submodules/lucene/` - Directory removed from git and filesystem

### Verification Steps

```bash
# Verify submodule is gone
git submodule status | grep lucene  # Should return nothing

# Verify .gitmodules doesn't reference lucene
cat .gitmodules | grep lucene  # Should return nothing

# Verify directory is gone
ls submodules/ | grep lucene  # Should return nothing
```

### Commit

```bash
git commit -m "Remove lucene git submodule

Removed submodules/lucene (custom Lucene 7.3.0 build) from repository.
The project now uses official Apache Lucene 9.12.3 from Maven Central.

Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

---

## Phase 3: Delete Build Script & Documentation

**Goal**: Remove the now-orphaned build script and outdated documentation files.

**Why Third**: Files are no longer referenced, safe to delete.

### Files to Delete in Main Repo

```bash
# Build script
source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh

# Documentation in thorg-vault
dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.lucene-9-upgrade-plan.md
dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.md
```

### Deletion Commands

```bash
# Delete build script
git rm source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh

# Delete documentation
git rm dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.lucene-9-upgrade-plan.md
git rm dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.md
```

### Commit Main Repo

```bash
git commit -m "Delete custom Lucene build script and documentation

Removed:
- _build_lucene_and_publish_to_local_if_not_there.sh (build script)
- Forked Lucene documentation files (now obsolete)

All documentation is preserved in git history.
Project now uses official Apache Lucene 9.12.3.

Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

### File in Test Data Submodule (OPTIONAL/DEFERRED)

**File**: `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md`

**Status**: **DEFERRED** - Not blocking main cleanup

**Rationale**:
- Requires separate repo PR/merge workflow
- Would block main cleanup completion
- Follows Pareto principle (main cleanup = 80%+ value)
- File is preserved in git history
- Can be cleaned up in follow-up if needed

**If pursuing later** (optional):
```bash
cd submodules/thorg-submodule-test-data
git checkout -b cleanup-lucene-7-3-0-docs
git rm thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md
git commit -m "Delete outdated Lucene 7.3.0 research notes"
git push origin cleanup-lucene-7-3-0-docs
# Create PR, wait for merge, then update submodule reference in main repo
```

### Verification

```bash
# Verify files are deleted
ls source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh  # Should not exist
ls dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.*  # Should not exist

# Search for any remaining references
rg -i "lucene.*7.*3.*0" --type-not json --type-not lock
rg -i "forked.*lucene"
rg "_build_lucene_and_publish"
```

---

## Phase 4: Verification & Final Testing

**Goal**: Ensure everything still works after cleanup.

**Why Last**: Comprehensive verification that nothing was missed.

### Build Verification

```bash
# Full clean build from kotlin-mp root
cd source/libraries/kotlin-mp
./build.sh

# Verify it uses official Lucene 9.12.3 (check build output)
# Should see: org.apache.lucene:lucene-core:9.12.3
```

### Test Verification

```bash
# Run tests
cd source/libraries/kotlin-mp
./gradlew jvmTest
```

### Reference Search

Search for any remaining references to custom Lucene:

```bash
# From THORG_ROOT
# Search for version references
rg -i "7\.3\.0.*lucene|lucene.*7\.3\.0" --type sh --type kt --type md

# Search for build script references
rg "_build_lucene_and_publish"

# Search for forked lucene references
rg -i "forked.*lucene"

# Search for submodule path references
rg "submodules/lucene" --type sh --type kt --type md

# Search for any other lucene submodule references
rg "LUCENE_SUBMODULE"
```

Expected: No results (except possibly in git logs or .ai_out directories)

### Final Checklist

- [ ] All script references removed
- [ ] Git submodule removed completely
- [ ] Build script deleted
- [ ] Documentation deleted
- [ ] Build succeeds
- [ ] Tests pass
- [ ] No remaining references found
- [ ] Git history clean and understandable

### Final Commit (if needed)

If any cleanup or adjustments needed:

```bash
git add -A
git commit -m "Final cleanup adjustments for Lucene migration

[Describe any final changes]

Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

---

## Summary of Expected Commits

1. **Phase 1**: "Remove calls to custom Lucene build script"
2. **Phase 2**: "Remove lucene git submodule"
3. **Phase 3**: "Delete custom Lucene build script and documentation"
4. **Phase 4**: "Final cleanup adjustments" (only if needed)

**Note**: Test data submodule cleanup has been deferred (non-blocking)

---

## Rollback Strategy

If issues are discovered at any phase:

```bash
# Rollback last commit
git reset --hard HEAD~1

# Or rollback to specific commit
git reset --hard <commit-hash>

# Or create a revert commit
git revert <commit-hash>
```

Each phase is atomic and can be rolled back independently.

---

## Notes & Considerations

### Maven Cache

The pattern-based cache clearing in `shell/env/modules/thorg_dev.sh` (lines 46-51) includes "lucene". This is **intentional and beneficial**:
- Clears old custom Lucene 7.3.0 artifacts
- Also clears official Lucene 9.12.3 when full cache clear is needed
- **No change needed** - keep as-is

### Java 8 Requirement

The Java 8 check in `_verify_and_set_java_env_variables.sh` is **kept in place** because:
- May be needed for other projects or tools
- Only the comment is updated to clarify it's no longer needed for Lucene
- Removing the check entirely might break other workflows

### Git History

All deleted files are **preserved in git history**:
- Can be recovered if needed
- History shows why they were removed
- Clean current state without losing information

### Branch Strategy

- Work is done on: `clean-up-of-old-lucene` branch
- After verification, merge to: `master` branch
- Feature branch allows safe experimentation

---

## Estimated Effort

- **Phase 1**: 15-20 minutes (edit files, test, commit)
- **Phase 2**: 10-15 minutes (git operations, verify, commit)
- **Phase 3**: 5-10 minutes (delete files, commit - simplified without submodule workflow)
- **Phase 4**: 20-30 minutes (full build, tests, verification)
- **Total**: ~45-60 minutes (reduced from original estimate)

---

## Success Criteria

The cleanup is successful when:

1. ✅ All references to custom Lucene build removed
2. ✅ Lucene submodule completely removed from repository
3. ✅ Build succeeds using official Lucene 9.12.3 from Maven Central
4. ✅ All tests pass
5. ✅ No orphaned files or references remain
6. ✅ Git history is clean and understandable
7. ✅ Maven cache clearing still works correctly

---

## Plan Review Summary

### Reviewer Feedback Integration

The plan was reviewed and **ALL feedback was incorporated**:

1. **Test Data Submodule** (CRITICAL): Changed from blocking to OPTIONAL/DEFERRED
   - Rationale: Follows Pareto principle, avoids blocking on separate repo workflow
   - Impact: Reduced complexity, removed dependency

2. **Git Automation**: Updated to use `git config -f .gitmodules --remove-section`
   - Rationale: More robust and automated
   - Impact: Better automation, less error-prone

3. **Verification Patterns**: Enhanced ripgrep patterns for better searching
   - Rationale: More efficient, clearer intent
   - Impact: Improved verification quality

4. **Additional Checks**: Added `rg "submodules/lucene"` to verification
   - Rationale: Catches hardcoded path references
   - Impact: More thorough verification

### Readiness Status

**STATUS**: ✅ **READY FOR IMPLEMENTATION**

- All reviewer concerns addressed
- Plan simplified and improved
- No blocking dependencies
- Clear rollback strategy
- Estimated time: 45-60 minutes
- Risk level: LOW

### Key Improvements from Review

- **Simplified**: Removed blocking submodule workflow
- **Automated**: Better git commands
- **Verified**: Enhanced verification checks
- **Faster**: Reduced from ~1 hour to 45-60 minutes

The plan is now optimized for execution while maintaining safety and thoroughness.
