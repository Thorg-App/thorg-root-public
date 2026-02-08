# PLANNER Private Context - version-bump-automation

## Research Summary

### Current State Analysis
1. **Version Location**: Hardcoded in `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts` line 12: `version = "0.1"`
2. **Current Version Format**: "0.1" (not semver compliant)
3. **Target Format**: "0.0.1" (semver: MAJOR.MINOR.PATCH)
4. **Project Structure**:
   - Uses Gradle Version Catalog (`gradle/libs.versions.toml`) for dependency versions
   - Has gradle.properties files at multiple levels (root, module-specific)
   - thorgServer is a JVM-only module with Micronaut framework
5. **No Existing Version Management**: No version bump scripts found

### Best Practices Research
- **Gradle 2025**: Version Catalog (libs.versions.toml) for dependencies, gradle.properties for build config
- **Version Bump Scripts**: Multiple approaches available (semver-tool, shell-semver, custom bash)
- **Simplicity**: Custom inline bash solution is simplest for our needs (KISS principle)

## Design Decisions

### 1. Version File Location
**DECISION**: Use `version.txt` in thorgServer directory
**RATIONALE**:
- Simple, language-agnostic format
- Easy to read/write from both Gradle and shell scripts
- Follows SRP: one file, one responsibility (storing version)
- Not using gradle.properties because: (1) it's for build config, not app version, (2) already has JVM args in thorgServer/gradle.properties
- Not using Version Catalog because: (1) it's for library dependencies, not app version, (2) mixing concerns

### 2. Version Bump Script Approach
**DECISION**: Single parameterized bash script (no external dependencies)
**RATIONALE**:
- KISS: ~30 lines of bash total vs 3 separate scripts with duplication
- DRY: Zero duplication - all validation/error handling in one place
- PARETO: 80/20 - simple version increment covers 100% of needs
- NO-HACKS: Pure bash arithmetic, no string parsing tricks
- Self-contained: No network dependencies or external tools
- Follows project patterns: Other scripts in codebase are self-contained
- **REVISED FROM ITERATION 1**: Originally planned 3 separate scripts, reviewer correctly identified DRY violation

### 3. Script Consolidation (Iteration 1 Revision)
**DECISION**: Use single `version_bump.sh <patch|minor|major>` instead of three separate scripts
**RATIONALE**:
- DRY principle: Eliminates ~69 lines of duplicated code
- Single point of maintenance for validation, error handling, atomic writes
- Easier to test (one script with three modes vs three separate scripts)
- Same user experience with slightly different invocation
- Reviewer feedback was correct - original approach violated DRY

### 4. Gradle Integration
**DECISION**: Read version.txt in build.gradle.kts
**RATIONALE**:
- Single source of truth (version.txt)
- Gradle can easily read text files
- Fail-fast if version.txt missing or malformed

### 5. Version Format
**DECISION**: "0.0.1" (start fresh with patch version)
**RATIONALE**:
- Semver compliant: MAJOR.MINOR.PATCH
- Start at 0.0.1 signals pre-1.0 development
- Clear migration from "0.1" (was it major.minor? unclear)

## Implementation Plan Structure

### Files to Create:
1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/version.txt` - Contains "0.0.1"
2. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/version_bump.sh` - Single parameterized script

### Files to Modify:
1. `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts` - Read from version.txt

### Testing Strategy:
1. Unit test: version.txt format validation
2. Integration test: Gradle build picks up version correctly
3. Manual test: Run each bump script, verify version increments
4. Edge case: Verify version wrapping (e.g., 0.9 -> 0.10, not 0.10)

## Risk Analysis

### LOW RISK:
- Simple text file read/write
- No complex parsing
- Fail-fast on errors

### MITIGATIONS:
- Validation in bump scripts (check version.txt exists, has valid format)
- Atomic writes (write to temp file, then move)
- Clear error messages

## Iteration History

### Iteration 1 - Reviewer Feedback Incorporated
**Feedback**: CRITICAL DRY violation - three scripts with ~90% duplication
**Decision**: INCORPORATED - Consolidate to single parameterized script
**Rationale**: Reviewer was correct. DRY violation creates maintenance burden. Single script is simpler overall and easier to maintain.
**Changes Made**:
- Updated design decision #2 to use single script
- Updated design decision #3 to document consolidation rationale
- Updated file list to show single version_bump.sh
- Will update implementation_steps.md to reflect consolidated approach

## Open Questions: NONE
All decisions finalized based on project patterns, best practices, and reviewer feedback.
