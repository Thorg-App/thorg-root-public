# PLANNER - Private Context & Analysis

## Research Summary

### Current State Analysis

#### Files/Directories Verified to Exist:
1. **Custom build script**: `/source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh` - EXISTS
2. **Lucene submodule**: `submodules/lucene` - EXISTS (initialized, checked out)
3. **Gitmodules entry**: Present in `.gitmodules`
4. **Documentation files**:
   - `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.lucene-9-upgrade-plan.md` - EXISTS
   - `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.md` - EXISTS
   - `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md` - EXISTS
   - `.ai_out/lucene-upgrade-to-10.3.1/` - DOES NOT EXIST (already deleted or never existed)

#### References Found via Grep:

**Direct calls to `_build_lucene_and_publish_to_local_if_not_there.sh`:**
- `source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh:20`
- `source/libraries/kotlin-mp/nuclear_clean_build.sh:43`
- `source/libraries/kotlin-mp/build.sh:6`

**Calls to lucene submodule build script:**
- `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.sh` (function `_build_and_publish_lucene_if_its_not_in_local_maven`)

**References to `submodules/lucene`:**
- `.gitmodules` - submodule registration
- `clean.sh:11-12` - cleaning lucene
- Multiple documentation files (some to be deleted)
- `source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh` - the script itself

**Comments/References:**
- `source/app/thorg-vscode/copy_thorg_server_to_vsc_from_original_THORG_ROOT.sh:7` - comment about submodule complications
- `shell/scripts/_verify_and_set_java_env_variables.sh:21` - comment about Java 8 for Lucene 7.3.0
- `shell/env/modules/thorg_dev.sh:46-51` - maven cache clearing patterns including "lucene"

### Key Constraints & Risk Mitigation

1. **Git Submodule Removal Order**:
   - Must follow proper git submodule removal process
   - Remove from `.gitmodules` → `git submodule deinit` → `git rm` → delete directory
   - This ensures clean git state

2. **Build Still Works**:
   - After cleanup, must verify builds still succeed
   - Current branch: `clean-up-of-old-lucene`
   - Base branch: `master`
   - Builds now use official Lucene 9.12.3 from Maven Central

3. **Maven Cache**:
   - Pattern-based clearing in `thorg_dev.sh` includes "lucene"
   - This is BENEFICIAL - removes old 7.3.0 artifacts
   - No change needed (keeps current behavior)

4. **Documentation in Submodule**:
   - `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md`
   - This is in a DIFFERENT submodule (test-data)
   - Safe to delete - git history preserves it
   - That submodule is private, so changes need separate commit

### Edge Cases & Considerations

1. **Java 8 Requirement**:
   - Comment in `_verify_and_set_java_env_variables.sh` about Java 8 for Lucene 7.3.0
   - Should be updated to reflect that Java 8 check is now obsolete for our use case
   - BUT: Keep Java 8 check in place if other projects still need it
   - Decision: Just remove/update the comment, not the check itself

2. **Worktree Complications**:
   - Comment in `copy_thorg_server_to_vsc_from_original_THORG_ROOT.sh` mentions submodule complications with worktrees
   - This pain point goes away with submodule removal
   - Update comment to reflect this improvement

3. **Maven Cache Clearing**:
   - Pattern "lucene" in `thorg_dev.sh` will still clear Lucene artifacts
   - This is GOOD - clears both old custom build AND official Lucene when needed
   - Leave as-is (no change needed)

4. **Clean Script**:
   - `clean.sh` explicitly calls lucene clean script
   - Must remove this call since submodule won't exist

## Implementation Strategy

### Phase-Based Approach

**Phase 1: Remove Script References (Safest First)**
- Remove calls to `_build_lucene_and_publish_to_local_if_not_there.sh` from shell scripts
- Update/remove related comments
- Test builds still work (scripts just skip the call)
- COMMIT: "Remove calls to custom Lucene build script"

**Phase 2: Remove Git Submodule (Git Operations)**
- Use `git config -f .gitmodules --remove-section` to remove lucene entry
- Run `git submodule deinit -f submodules/lucene`
- Run `git rm -f submodules/lucene`
- Remove physical directory (if any remnants)
- COMMIT: "Remove lucene submodule"

**Phase 3: Delete Build Script & Documentation**
- Delete `_build_lucene_and_publish_to_local_if_not_there.sh`
- Delete thorg-vault documentation files
- **OPTIONAL/DEFERRED**: Test-data vault documentation file cleanup
- COMMIT main repo: "Delete custom Lucene build artifacts"

**Phase 4: Verification**
- Run full build to verify everything works
- Run tests to ensure no breakage
- Enhanced verification searches (including submodule path references)
- COMMIT: Any final adjustments if needed

### Reviewer Feedback Integration

**Test Data Submodule Decision (CRITICAL)**:
- ACCEPTED: Made test-data submodule cleanup OPTIONAL/DEFERRED
- Rationale: Blocking on separate repo PR merge violates Pareto/KISS principles
- The file is: `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md`
- Can be cleaned up in follow-up if/when needed
- Preserved in git history, minimal impact

**Automation Improvements**:
- ACCEPTED: Use `git config` for .gitmodules editing (more robust)
- ACCEPTED: Improved ripgrep patterns in verification
- ACCEPTED: Added `rg "submodules/lucene"` to verification checks

### Rationale for Order

1. **Scripts First**: Removing references before removing the submodule is safer
   - Scripts will just skip missing files (fail gracefully or no-op)
   - Easier to revert if issues found

2. **Submodule Next**: Git operations in one focused commit
   - Clean git history
   - Single atomic operation for submodule removal

3. **Cleanup Last**: Remove orphaned files after they're no longer referenced
   - Clear intent in git history
   - Easy to understand what was deleted and why

4. **Verification**: Ensure everything still works
   - Catch any missed references
   - Build confidence in the cleanup

## File-by-File Decisions

### Shell Scripts (Phase 1)

| File | Action | Notes |
|------|--------|-------|
| `source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh` | Remove line 20 | Delete call to build script |
| `source/libraries/kotlin-mp/nuclear_clean_build.sh` | Remove line 43 | Delete call to build script |
| `source/libraries/kotlin-mp/build.sh` | Remove line 6 | Delete call to build script |
| `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.sh` | Remove function & call (lines 1-6) | Delete entire function and its usage |
| `source/app/thorg-vscode/copy_thorg_server_to_vsc_from_original_THORG_ROOT.sh` | Update comment (line 7) | Clarify that submodule complication is now resolved |
| `shell/scripts/_verify_and_set_java_env_variables.sh` | Update comment (line 21) | Update comment about Java 8 requirement |
| `shell/env/modules/thorg_dev.sh` | NO CHANGE | Maven cache clearing is still useful |
| `clean.sh` | Remove lines 11-12 | Remove lucene cleaning section |

### Git Submodule (Phase 2)

| Item | Action | Command |
|------|--------|---------|
| `.gitmodules` | Remove entry | Manual edit OR `git submodule deinit` |
| Submodule registration | Deinit | `git submodule deinit -f submodules/lucene` |
| Submodule from git | Remove | `git rm -f submodules/lucene` |
| Physical directory | Delete if exists | `rm -rf submodules/lucene` |

### Build Script & Documentation (Phase 3)

| File | Action | Notes |
|------|--------|-------|
| `source/libraries/kotlin-mp/_build_lucene_and_publish_to_local_if_not_there.sh` | Delete | Main build script |
| `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.lucene-9-upgrade-plan.md` | Delete | Upgrade planning doc |
| `dendron_notes/thorg-vault/t.doc.internal.java.forked.lucene.md` | Delete | Forked Lucene doc |
| `submodules/thorg-submodule-test-data/thorg-vault-private/tm.research.lookup.lucene.7_3_0_version.md` | Delete in submodule | Separate commit in test-data repo |
| `.ai_out/lucene-upgrade-to-10.3.1/` | Already gone | Nothing to do |

### Verification (Phase 4)

- Run `./source/libraries/kotlin-mp/build.sh` - should succeed using official Lucene 9
- Run tests - should pass
- Check for any missed references via grep

## Risk Assessment

### Low Risk Items
- Removing script calls (scripts will just skip)
- Updating comments
- Deleting documentation (preserved in git history)

### Medium Risk Items
- Submodule removal (standard git operation, but needs care)
- Deleting build script (could be referenced elsewhere)

### Mitigation
- Work in feature branch (`clean-up-of-old-lucene`)
- Commit frequently with clear messages
- Test builds after each phase
- Can revert individual commits if issues found

## Success Criteria

1. All references to custom Lucene build removed
2. Lucene submodule completely removed from repo
3. Build succeeds using official Lucene 9.12.3
4. Tests pass
5. Git history clean and understandable
6. No orphaned files or references

## Plan Review Cycle - Decision Summary

### Feedback Received from PLAN_REVIEWER

The reviewer provided 4 pieces of feedback. Here's my evaluation and decision on each:

#### 1. Test Data Submodule Complexity (CRITICAL) - ✅ ACCEPTED

**Reviewer's Concern**: Phase 3's test data submodule workflow could block completion due to:
- Requiring push access to separate repository
- Dependency on PR/merge in different repo
- Potential blocking of main cleanup task

**My Evaluation**: VALID - The concern is legitimate and aligns with our principles:
- **Pareto Principle**: Main repo cleanup = 80%+ of value
- **KISS**: Blocking on submodule PR adds unnecessary complexity
- **Pragmatism**: File is preserved in git history, minimal impact if deferred

**Decision**: Made test-data submodule cleanup OPTIONAL/DEFERRED
- Marked as non-blocking in plan
- Can be pursued as follow-up if needed
- Documented how to do it if pursued later

**Impact**: Reduced estimated time by ~10 minutes, removed blocking dependency

#### 2. .gitmodules Editing Automation - ✅ ACCEPTED

**Reviewer's Suggestion**: Use `git config -f .gitmodules --remove-section` instead of manual edit

**My Evaluation**: VALID - Improvement aligns with our principles:
- More robust and automated
- Less error-prone than manual editing
- Still clearly documented

**Decision**: Updated Phase 2 to use `git config` command

**Impact**: Minor - better automation, same outcome

#### 3. Verification Grep Patterns - ✅ ACCEPTED

**Reviewer's Suggestion**: Use ripgrep built-in filtering instead of piping to grep

**My Evaluation**: VALID - Technical improvement:
- More efficient
- Better use of ripgrep capabilities
- Clearer intent

**Decision**: Updated Phase 4 verification to use better ripgrep patterns:
- `rg -i "7\.3\.0.*lucene|lucene.*7\.3\.0"` instead of piping to grep
- More explicit pattern matching

**Impact**: Very low - mostly style/efficiency improvement

#### 4. Additional Verification Search - ✅ ACCEPTED

**Reviewer's Suggestion**: Add `rg "submodules/lucene"` to catch hardcoded path references

**My Evaluation**: VALID - Good safety check:
- Low cost to add
- Catches any missed path references
- Improves verification completeness

**Decision**: Added to Phase 4 verification commands

**Impact**: Very low - extra safety check

### Rejected Feedback

**None** - All reviewer feedback was valid and adopted.

### Final Assessment

The plan is now **READY FOR IMPLEMENTATION** with:
1. ✅ Reduced complexity (test-data submodule deferred)
2. ✅ Better automation (.gitmodules via git config)
3. ✅ Improved verification (better patterns, additional checks)
4. ✅ Reduced estimated time (45-60 min vs 1 hour)
5. ✅ No blocking dependencies

**Confidence Level**: HIGH - Plan is solid, improvements adopted, ready to execute
