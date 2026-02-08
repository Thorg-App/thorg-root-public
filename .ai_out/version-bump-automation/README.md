# Version Bump Automation - Planning Complete

## Planning Status: COMPLETE ✅

The PLANNER agent has completed comprehensive planning for the version-bump-automation feature.

---

## Quick Summary

**Goal**: Replace hardcoded version "0.1" in thorgServer with file-based version management and automated bump scripts.

**Approach**: Simple file-based solution with custom bash scripts
- Store version in `version.txt` (format: `0.0.1`)
- Three bump scripts: `version_bump_patch.sh`, `version_bump_minor.sh`, `version_bump_major.sh`
- Gradle reads version from file

**Principles**: KISS, PARETO, SRP, DRY, NO-HACKS

---

## Planning Documents

### Core Planning
1. **[overview.md](./plan/overview.md)** - Solution architecture and approach
2. **[implementation_steps.md](./plan/implementation_steps.md)** - Step-by-step implementation guide
3. **[testing_strategy.md](./plan/testing_strategy.md)** - Comprehensive testing approach

### Supporting Documents
4. **[alternatives_considered.md](./plan/alternatives_considered.md)** - Why other approaches were rejected
5. **[decision_rationale.md](./plan/decision_rationale.md)** - How decisions align with principles

### Context Files
6. **[PLANNER__PUBLIC.md](./PLANNER__PUBLIC.md)** - High-level decisions and interfaces
7. **[PLANNER__PRIVATE.md](./PLANNER__PRIVATE.md)** - Internal planning state and research

---

## Key Decisions

### 1. Version Storage: Plain Text File
**File**: `version.txt` in thorgServer directory
**Format**: `0.0.1` (semver: MAJOR.MINOR.PATCH)
**Rationale**: Simplest format that works, language-agnostic

### 2. Bump Scripts: Custom Bash
**Choice**: ~15-line self-contained bash scripts
**Rejected**: External tools (semver-tool), Python, Gradle tasks
**Rationale**: KISS + PARETO - minimal code covers 100% of needs

### 3. No External Dependencies
**Choice**: Pure bash arithmetic
**Benefits**: Self-contained, fast, no network dependencies
**Alignment**: Matches project patterns (other scripts are self-contained)

### 4. Version Format: 0.0.1 (Not 0.1.0)
**Choice**: Start fresh with unambiguous semver
**Rationale**: Old "0.1" was unclear (major.minor? minor.patch?)

### 5. Atomic File Writes
**Pattern**: Write to `.tmp` file, then `mv` to `version.txt`
**Benefit**: Crash-safe, no partial writes

---

## Implementation Checklist

Ready to hand off to IMPLEMENTER agent:

- [ ] Create `version.txt` with `0.0.1`
- [ ] Create `version_bump_patch.sh`
- [ ] Create `version_bump_minor.sh`
- [ ] Create `version_bump_major.sh`
- [ ] Modify `build.gradle.kts` to read from version.txt
- [ ] Make scripts executable
- [ ] Test version bumps
- [ ] Test Gradle integration
- [ ] Test error handling
- [ ] Commit changes

---

## Files to Create

All in: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/`

1. `version.txt` - Contains "0.0.1"
2. `version_bump_patch.sh` - Increments patch (0.0.1 → 0.0.2)
3. `version_bump_minor.sh` - Increments minor (0.0.1 → 0.1.0)
4. `version_bump_major.sh` - Increments major (0.0.1 → 1.0.0)

## Files to Modify

1. `build.gradle.kts` - Change line 12 from `version = "0.1"` to `version = file("version.txt").readText().trim()`

---

## Script Interface

### version_bump_*.sh Contract
```bash
# Input: version.txt in same directory
# Output: Updated version.txt
# Exit: 0 on success, non-zero on failure
# Validation: Checks version format before modifying
# Atomicity: Uses temp file for safe writes
```

### Example Usage
```bash
cd /path/to/thorgServer
./version_bump_patch.sh
# Output: Version bumped: 0.0.1 -> 0.0.2
```

---

## Testing Strategy

1. **Unit Tests**: Each script increments correctly
2. **Validation**: Scripts reject invalid formats
3. **Gradle Integration**: Version picked up in build
4. **Edge Cases**: Large numbers, rapid bumps
5. **Error Handling**: Clear messages for failures

See [testing_strategy.md](./plan/testing_strategy.md) for full details.

---

## Estimated Effort

- **Implementation**: ~40 minutes
- **Testing**: ~20 minutes
- **Total**: ~1 hour

---

## Next Steps

1. Review planning documents
2. Approve approach OR raise questions
3. Hand off to IMPLEMENTER agent for execution

---

## Questions or Concerns?

Review the detailed planning documents above. Key areas to check:

- **[alternatives_considered.md](./plan/alternatives_considered.md)** - Why not gradle.properties? Why not Version Catalog?
- **[decision_rationale.md](./plan/decision_rationale.md)** - How decisions align with KISS, PARETO, SRP, etc.
- **[implementation_steps.md](./plan/implementation_steps.md)** - Clear, step-by-step instructions

If any blocking issues or questions arise, raise them before proceeding to implementation.

---

## References

Research sources consulted:
- [Gradle Best Practices (2025)](https://docs.gradle.org/current/userguide/best_practices_general.html)
- [Version Catalogs](https://docs.gradle.org/current/userguide/version_catalogs.html)
- [semver-tool GitHub](https://github.com/fsaintjacques/semver-tool)
- [shell-semver GitHub](https://github.com/fmahnke/shell-semver)
- [Semantic Versioning 2.0.0](https://semver.org/)
