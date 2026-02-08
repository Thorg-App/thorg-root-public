# Decision Rationale - version-bump-automation

This document explains the key decisions made and how they align with project principles.

---

## Decision 1: version.txt File Location

### Decision
Place `version.txt` in `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/`

### Rationale
- **Locality**: Version is specific to thorgServer, not shared across modules
- **Discoverability**: Next to build.gradle.kts where it's used
- **Simplicity**: No need to resolve paths across directories

### Principle Alignment
- **SRP**: Version file lives with the module it versions
- **KISS**: Obvious location, no path resolution needed

---

## Decision 2: Plain Text vs. Structured Format

### Decision
Use plain text file containing only the version string

### Rationale
- **PARETO**: 20% complexity (plain text) gives 100% value (version storage)
- **YAGNI**: No current need for metadata (build date, git hash, etc.)
- **Simplicity**: `cat version.txt` is all you need to read it

### What This Avoids
- JSON parsing in bash (complex, error-prone)
- YAML/TOML dependencies
- Extra noise in version file

### Principle Alignment
- **KISS**: Simplest format that works
- **DRY**: Single value, single line
- **NO-HACKS**: No string parsing tricks needed

---

## Decision 3: Custom Bash Scripts vs. External Tools

### Decision
Write ~15-line custom bash scripts instead of using semver-tool or other libraries

### Comparison

| Aspect | Custom Bash | semver-tool | Python Script |
|--------|-------------|-------------|---------------|
| Lines of code | ~15 per script | 1000+ | ~20 per script |
| External dependency | None | Yes (download) | Python3 |
| Features | Exactly what we need | Many unused | More than needed |
| Maintenance | Full control | Track upstream | Track Python versions |
| PARETO score | High (20% effort, 100% value) | Low (100% effort, 20% value used) | Medium |

### Rationale
- **80/20 Rule**: Simple increment covers 100% of our use cases
- **NO-HACKS**: Pure bash arithmetic, no string parsing hacks
- **Self-Contained**: No network dependencies or external tools
- **Alignment**: Other project scripts are self-contained bash

### Principle Alignment
- **PARETO**: Minimal code for maximum value
- **KISS**: Obvious, straightforward implementation
- **NO-HACKS**: Clean arithmetic operations

---

## Decision 4: Semver 0.0.1 (Not 0.1.0)

### Decision
Start with `0.0.1` instead of migrating `0.1` → `0.1.0`

### Rationale
- **Clarity**: Old "0.1" was ambiguous (major.minor? minor.patch?)
- **Fresh Start**: Signals version management change
- **Pre-1.0 Convention**: 0.0.x is common for early development
- **Explicitness**: Three components are clearer than two

### Alternative Considered
- Map `0.1` → `0.1.0` (interpret as major.minor.patch)
  - Rejected: Unclear what "0.1" meant historically
  - Better to start fresh with unambiguous semver

### Principle Alignment
- **Be Explicit**: Clear semver format over ambiguous two-part version
- **KISS**: Start simple with 0.0.1

---

## Decision 5: Atomic Writes with Temp Files

### Decision
Write to `.tmp` file first, then atomically move to `version.txt`

### Code Pattern
```bash
TEMP_FILE="${VERSION_FILE}.tmp"
echo "${NEW_VERSION}" > "${TEMP_FILE}"
mv "${TEMP_FILE}" "${VERSION_FILE}"
```

### Rationale
- **Atomicity**: `mv` is atomic on most filesystems
- **Crash Safety**: Interrupted write leaves old version intact
- **No Partial Writes**: Either old or new version, never corrupted

### Alternative Considered
- Direct write: `echo "${NEW_VERSION}" > "${VERSION_FILE}"`
  - Rejected: Risk of partial write if interrupted

### Principle Alignment
- **Resource Management**: Proper handling of file writes
- **NO-HACKS**: Use proper atomic operations

---

## Decision 6: Validation in Bump Scripts

### Decision
Validate version format before bumping

### Validation Regex
```bash
if ! [[ "${CURRENT_VERSION}" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  echo "ERROR: Invalid version format" >&2
  exit 1
fi
```

### Rationale
- **Fail Fast**: Catch errors early, before modification
- **Clear Errors**: Tell user exactly what's wrong
- **Prevent Corruption**: Don't write invalid versions

### Alternative Considered
- Assume valid format, let Gradle catch errors
  - Rejected: Late feedback, harder to debug

### Principle Alignment
- **Be Explicit**: Validate assumptions upfront
- **KISS**: Simple regex validation

---

## Decision 7: Script Output Format

### Decision
Print clear, actionable messages

### Example Output
```
Version bumped: 0.0.1 -> 0.0.2
```

### Error Example
```
ERROR: version.txt not found at /path/to/version.txt
Expected format: MAJOR.MINOR.PATCH (e.g., 0.0.1)
```

### Rationale
- **User-Friendly**: Clear feedback on success
- **Actionable Errors**: Tell user what's wrong AND how to fix
- **Visibility**: Confirm operation completed

### Principle Alignment
- **Be Explicit**: Clear communication over silent operation

---

## Decision 8: No Git Integration (Yet)

### Decision
Version bump scripts do NOT:
- Create git commits
- Create git tags
- Update changelog

### Rationale
- **SRP**: One responsibility - bump version number
- **Flexibility**: User decides when to commit/tag
- **YAGNI**: Not needed for initial implementation
- **Composability**: Can be added later without changing interface

### Future Extension
Scripts can be wrapped if needed:
```bash
./version_bump_patch.sh
git add version.txt
git commit -m "Bump version to $(cat version.txt)"
git tag "v$(cat version.txt)"
```

### Principle Alignment
- **SRP**: Do one thing well
- **KISS**: Minimal scope for v1
- **PARETO**: Core functionality covers 80% of needs

---

## Decision 9: No Version Prefix (v0.0.1 vs 0.0.1)

### Decision
Store pure semver without "v" prefix in version.txt

### Format
```
0.0.1
```
NOT:
```
v0.0.1
```

### Rationale
- **Simplicity**: Cleaner format
- **Flexibility**: Can add "v" prefix when needed (git tags, display)
- **Gradle Compatibility**: Gradle expects numeric version

### Usage
- **File**: `0.0.1`
- **Git Tag** (future): `v0.0.1` (add prefix when creating tag)
- **JAR Name**: `thorgServer-0.0.1.jar` (Gradle adds module name)

### Principle Alignment
- **KISS**: Store simplest form, transform as needed

---

## Decision 10: Location of Bump Scripts

### Decision
Place bump scripts in same directory as version.txt (thorgServer/)

### Rationale
- **Locality**: Scripts and data live together
- **Discoverability**: Easy to find related files
- **Path Simplicity**: Scripts can use relative path to version.txt

### Alternative Considered
- Place scripts in kotlin-mp root directory
  - Rejected: Requires absolute paths, less discoverable

### Script Discovery
```bash
cd /path/to/thorgServer
ls version*
# version.txt
# version_bump_major.sh
# version_bump_minor.sh
# version_bump_patch.sh
```

### Principle Alignment
- **SRP**: Version management files grouped together
- **Be Explicit**: Obvious where version tools live

---

## Summary: How Decisions Align with Principles

| Principle | How Applied |
|-----------|-------------|
| **SRP** | One file (version.txt) stores version; each script does one thing |
| **DRY** | Version defined once in version.txt, read by all consumers |
| **KISS** | Plain text file + simple bash arithmetic |
| **PARETO** | Minimal implementation covers 100% of needs |
| **NO-HACKS** | Clean regex validation, atomic file operations |
| **Be Explicit** | Clear format, validation, error messages |
| **Composition** | Independent scripts can be composed into workflows |
| **Favor Immutability** | Atomic writes (old version → new version, no mutation) |

---

## Trade-offs Accepted

### What We Gain
- Simplicity
- No external dependencies
- Fast execution
- Easy to understand and maintain
- Full control

### What We Give Up
- Advanced features (version comparison, ranges)
- IDE integration for version bumping
- Automatic changelog generation
- Git tag automation

### Why This Trade-off is Good
- **YAGNI**: We don't need those features yet
- **Extensible**: Can add features later without breaking interface
- **80/20**: Simple solution covers all current needs

---

## Success Metrics

This solution succeeds if:
1. ✅ Version is easy to bump (one command)
2. ✅ Version is easy to read (cat version.txt)
3. ✅ Gradle integration is seamless
4. ✅ No external dependencies
5. ✅ Clear error messages
6. ✅ Scripts are maintainable (future developers can understand)

All metrics are met by this design.
