# PLANNER Public Context - version-bump-automation

## Iteration 1 Status: REVISION COMPLETE

### Reviewer Feedback Decision: INCORPORATED

**Signal**: READY_FOR_REVIEW

---

## High-Level Approach

**DECISION**: Simple file-based version management with single parameterized bash script

### Key Design Choices

1. **Version Storage**: Plain text file `version.txt` in thorgServer directory
   - Single source of truth
   - Language-agnostic format
   - Easy to read from Gradle and shell scripts

2. **Version Format**: Semver `0.0.1` (MAJOR.MINOR.PATCH)
   - Migrating from `0.1` to `0.0.1`
   - Clear semantic versioning semantics

3. **Bump Script**: Single parameterized bash script (**REVISED from Iteration 0**)
   - `version_bump.sh patch` - Increments patch (0.0.1 -> 0.0.2)
   - `version_bump.sh minor` - Increments minor, resets patch (0.0.1 -> 0.1.0)
   - `version_bump.sh major` - Increments major, resets minor and patch (0.0.1 -> 1.0.0)

4. **Gradle Integration**: Read version from file in build.gradle.kts
   ```kotlin
   // Version managed in version.txt - use version_bump.sh to update
   version = file("version.txt").readText().trim()
   ```

## Rationale

### Why NOT gradle.properties?
- gradle.properties is for build configuration (JVM args, etc.)
- Mixing version with build config violates SRP
- thorgServer/gradle.properties already has content (JVM debug args)

### Why NOT Version Catalog (libs.versions.toml)?
- Version Catalog is for library dependencies, not application version
- Would mix concerns (dependency versions vs app version)

### Why Custom Script vs External Tools?
- **KISS**: ~60 lines of bash covers all needs
- **PARETO**: Simple increment covers 100% of use cases
- **NO-HACKS**: Pure bash arithmetic, no string parsing tricks
- **Self-contained**: No external dependencies or network calls
- Aligns with project patterns (other scripts are self-contained)

### Why Single Script vs Three Separate Scripts? (**ITERATION 1 REVISION**)
**Original Plan**: Three separate scripts (version_bump_patch.sh, version_bump_minor.sh, version_bump_major.sh)
**Reviewer Feedback**: CRITICAL DRY violation - ~90% code duplication
**Decision**: INCORPORATED - Consolidate to single parameterized script

**Rationale**:
- **DRY Compliance**: Zero duplication - validation/error handling appears once
- **Simpler Overall**: One script vs three (30 lines saved)
- **Easier Maintenance**: Bug fixes in one place
- **Easier Testing**: Test one script with three modes
- **Same UX**: `./version_bump.sh patch` vs `./version_bump_patch.sh` (minimal difference)
- **Trade-off**: Add 5 lines for parameter validation, save 69 lines of duplication (net win)

## Interfaces & Contracts

### version.txt Format
```
MAJOR.MINOR.PATCH
```
- Example: `0.0.1`
- No leading zeros (except in `0.x.y`)
- Single line, newline terminated
- No comments or metadata

### Bump Script Contract
- **Input**:
  - Argument: bump type (`patch`, `minor`, or `major`)
  - File: Reads `version.txt` in same directory
- **Output**: Writes updated version to `version.txt`
- **Exit Code**: 0 on success, non-zero on failure
- **Validation**:
  - Checks bump type argument is valid
  - Checks version format before modification
  - Provides usage message if argument invalid/missing
- **Atomicity**: Uses temp file + move for atomic writes
- **Error Messages**: Clear, actionable error messages with examples to stderr

### Gradle Integration Contract
- Reads `version.txt` at configuration time
- Fails build if file missing or malformed
- Version available as project.version property

## Testing Approach

1. **Argument Validation**: Test with invalid/missing bump type arguments
2. **Version Validation**: Script validates version.txt format
3. **Gradle Build**: Verify version picked up correctly
4. **Manual Testing**: Run script with all three bump types, verify increments
5. **Edge Cases**: Verify correct handling of version boundaries (e.g., 0.9 -> 0.10)

## Implementation Location

All files in: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/`

- `version.txt` (new)
- `version_bump.sh` (new) - **REVISED from three separate scripts**
- `build.gradle.kts` (modify)

---

## Iteration 1 Summary

### Changes from Original Plan
1. **Consolidated Scripts**: Three scripts → One parameterized script
2. **Documentation**: Updated all references to reflect single script
3. **Testing**: Simplified (one script to test vs three)
4. **Build Comment**: More concise comment in build.gradle.kts

### Why This Revision is Better
- ✅ Eliminates DRY violation (69 lines of duplication removed)
- ✅ Simpler to maintain (one script vs three)
- ✅ Easier to test (one script with three modes)
- ✅ Same functionality, less code
- ✅ Better alignment with project principles (DRY, KISS, PARETO)

### Acknowledgment
Reviewer correctly identified design flaw. Consolidation is the right solution. This demonstrates value of code review for planning documents.

**Status**: Planning revision complete, ready for re-review
