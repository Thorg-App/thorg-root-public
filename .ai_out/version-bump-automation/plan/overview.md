# Implementation Overview - version-bump-automation

## Objective
Replace hardcoded version `"0.1"` in thorgServer's build.gradle.kts with a file-based version management system using semver format and automated bump scripts.

## Solution Architecture

### Components
1. **version.txt** - Single source of truth for version number
2. **Bump Scripts** - Three bash scripts for version increments
3. **Gradle Integration** - Modified build.gradle.kts to read version from file

### Design Principles Applied
- **SRP**: version.txt has one job - store the version
- **DRY**: Version defined once, used everywhere
- **KISS**: Simple text file + bash arithmetic (no complex parsing)
- **PARETO**: Minimal implementation covers all use cases
- **NO-HACKS**: Clean, straightforward implementation

## Version Format Migration
- **Current**: `"0.1"` (unclear semantics - major.minor? minor.patch?)
- **Target**: `"0.0.1"` (clear semver: MAJOR.MINOR.PATCH)

## File Locations
All new files in: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/`

```
thorgServer/
├── version.txt (NEW)
├── version_bump_patch.sh (NEW)
├── version_bump_minor.sh (NEW)
├── version_bump_major.sh (NEW)
└── build.gradle.kts (MODIFY)
```

## Implementation Approach

### Phase 1: Create Version File and Scripts
1. Create `version.txt` with initial version `0.0.1`
2. Create three version bump scripts with:
   - Input validation
   - Semver increment logic
   - Atomic file writes
   - Error handling

### Phase 2: Integrate with Gradle
1. Modify `build.gradle.kts` to read from `version.txt`
2. Add validation for missing/malformed version file

### Phase 3: Testing
1. Verify each bump script works correctly
2. Verify Gradle picks up version
3. Test edge cases (version boundaries)

## Success Criteria
- ✅ Version stored in separate `version.txt` file
- ✅ Version follows semver format (0.0.1)
- ✅ Three working bump scripts (patch, minor, major)
- ✅ Gradle build reads version from file
- ✅ Clear error messages on failures
- ✅ All scripts executable and follow project conventions

## Dependencies
- None (self-contained bash scripts)

## Risks
- **LOW**: Simple file read/write operations
- **Mitigation**: Comprehensive validation and error handling

## Timeline Estimate
- Phase 1: ~30 minutes (create version.txt and scripts)
- Phase 2: ~10 minutes (modify build.gradle.kts)
- Phase 3: ~20 minutes (testing)
- **Total**: ~1 hour

## References
Research sources:
- [Gradle Best Practices (2025)](https://docs.gradle.org/current/userguide/best_practices_general.html)
- [Version Catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [semver-tool](https://github.com/fsaintjacques/semver-tool)
- [shell-semver](https://github.com/fmahnke/shell-semver)
- [Semantic Versioning 2.0.0](https://semver.org/)
