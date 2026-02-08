# Alternatives Considered - version-bump-automation

This document outlines alternative approaches that were considered and explains why they were not chosen.

---

## Alternative 1: Use gradle.properties

### Description
Store version in `gradle.properties` file:
```properties
version=0.0.1
```

Then in `build.gradle.kts`:
```kotlin
version = project.property("version") as String
```

### Pros
- Standard Gradle approach
- Properties file is well-understood by Gradle
- Easy to read from Gradle

### Cons
- **Violates SRP**: gradle.properties is for build configuration (JVM args, flags), not application metadata
- thorgServer already has gradle.properties with content (JVM debug args)
- Mixing version with build config creates cognitive overhead
- Less language-agnostic (Gradle-specific)

### Decision: **REJECTED**
**Rationale**: Mixing version with build configuration violates Single Responsibility Principle. version.txt is clearer and more focused.

---

## Alternative 2: Use Version Catalog (libs.versions.toml)

### Description
Add version to Gradle Version Catalog:
```toml
[versions]
thorgServer = "0.0.1"
```

Then in `build.gradle.kts`:
```kotlin
version = libs.versions.thorgServer.get()
```

### Pros
- Consistent with how other versions are managed
- Centralized version management
- Type-safe version access

### Cons
- **Violates Separation of Concerns**: Version Catalog is for library dependencies, not application version
- Mixes application version with dependency versions
- Version Catalog is in kotlin-mp root, while version is thorgServer-specific
- Harder to automate (TOML parsing in bash is complex)

### Decision: **REJECTED**
**Rationale**: Version Catalog is for dependency management, not application versioning. Using it for app version would mix concerns and complicate automation.

---

## Alternative 3: Use External Tool (semver-tool)

### Description
Download and use [semver-tool](https://github.com/fsaintjacques/semver-tool):
```bash
curl -o semver https://raw.githubusercontent.com/fsaintjacques/semver-tool/master/src/semver
chmod +x semver
./semver bump patch $(cat version.txt)
```

### Pros
- Feature-rich (comparison, validation, ranges)
- Battle-tested
- Handles edge cases

### Cons
- **External dependency**: Requires downloading from GitHub
- **PARETO violation**: 1000+ lines for simple increment (overkill)
- Network dependency for initial setup
- Another tool to maintain/update
- 95% of features unused for our needs

### Decision: **REJECTED**
**Rationale**: KISS principle - custom inline bash (~15 lines) covers 100% of our needs. External tool adds complexity without proportional benefit.

---

## Alternative 4: Python Script

### Description
Use Python for version bumping:
```python
#!/usr/bin/env python3
import re
import sys

with open('version.txt') as f:
    version = f.read().strip()

major, minor, patch = map(int, version.split('.'))
patch += 1

with open('version.txt', 'w') as f:
    f.write(f'{major}.{minor}.{patch}\n')
```

### Pros
- More readable for complex logic
- Better error messages
- Easier testing

### Cons
- Python dependency (not always available)
- More verbose than bash for simple operations
- Inconsistent with project (uses bash for scripts)
- Requires Python3 in environment

### Decision: **REJECTED**
**Rationale**: Bash is already used throughout the project. Python adds language dependency without clear benefit for this simple task.

---

## Alternative 5: Groovy Script in Gradle

### Description
Implement version bumping as Gradle tasks:
```kotlin
tasks.register("bumpPatch") {
    doLast {
        val versionFile = file("version.txt")
        val (major, minor, patch) = versionFile.readText().trim().split(".")
        versionFile.writeText("$major.$minor.${patch.toInt() + 1}")
    }
}
```

### Pros
- Integrated with build system
- Type-safe
- Can be called from Gradle

### Cons
- **Tight coupling**: Mixes version management with build tool
- Requires Gradle to bump version (slower than bash script)
- Less portable (can't run without Gradle)
- More boilerplate than simple bash script

### Decision: **REJECTED**
**Rationale**: Version bumping is independent of build process. Bash scripts are faster, simpler, and more portable.

---

## Alternative 6: Git Tags for Versioning

### Description
Store version as Git tags instead of file:
```bash
git tag -a v0.0.1 -m "Version 0.0.1"
```

Extract version in Gradle:
```kotlin
version = "git describe --tags".execute().text.trim()
```

### Pros
- Version tied to Git history
- Single source of truth (Git)
- Natural fit for release workflow

### Cons
- **Requires Git**: Doesn't work without Git repository
- **Build variability**: Different commits have different versions
- **Complex Gradle integration**: Need to execute shell commands
- **Slow**: Git operations slower than file read
- **Requires tags**: Clean working directory for accurate version

### Decision: **REJECTED**
**Rationale**: Too complex for current needs. Version should be simple file-based, not dependent on Git state.

---

## Alternative 7: Hardcoded with Constant File

### Description
Keep version in Kotlin constant file:
```kotlin
// Version.kt
object Version {
    const val VERSION = "0.0.1"
}
```

### Pros
- Type-safe
- Compile-time constant
- Can be used in Kotlin code

### Cons
- **Language-specific**: Kotlin-only, can't read from shell scripts
- **Requires compilation**: Must rebuild to change version
- **Awkward Gradle integration**: Need to parse Kotlin file
- **Build circular dependency**: Version needs to be available before compilation

### Decision: **REJECTED**
**Rationale**: Version should be buildtime metadata, not compiletime constant. Text file is simpler and more flexible.

---

## Alternative 8: JSON/YAML/TOML Config File

### Description
Store version in structured config:
```json
{
  "version": "0.0.1",
  "name": "thorgServer"
}
```

### Pros
- Extensible (can add metadata)
- Structured format
- Machine-readable

### Cons
- **Over-engineering**: JSON/YAML parser needed for single value
- **PARETO violation**: 10x complexity for 0% benefit
- More complex to parse in bash
- Adds noise (extra fields not needed)

### Decision: **REJECTED**
**Rationale**: KISS principle - plain text file is simplest for single value. Can migrate to structured format if needs grow.

---

## Summary Table

| Alternative | Complexity | Portability | KISS Score | Decision |
|-------------|-----------|-------------|------------|----------|
| gradle.properties | Low | Medium | Medium | ❌ REJECTED (violates SRP) |
| Version Catalog | Medium | Low | Low | ❌ REJECTED (wrong purpose) |
| External Tool | High | Low | Low | ❌ REJECTED (overkill) |
| Python Script | Medium | Medium | Medium | ❌ REJECTED (adds dependency) |
| Gradle Tasks | Medium | Low | Low | ❌ REJECTED (tight coupling) |
| Git Tags | High | Low | Low | ❌ REJECTED (complex) |
| Kotlin Constant | Medium | Low | Low | ❌ REJECTED (wrong layer) |
| JSON/YAML/TOML | Medium | Medium | Low | ❌ REJECTED (over-engineering) |
| **version.txt + bash** | **Low** | **High** | **High** | ✅ **CHOSEN** |

---

## Chosen Solution: version.txt + Custom Bash Scripts

### Why This Approach Wins

1. **KISS**: Simplest solution that works (15 lines of bash per script)
2. **PARETO**: Minimal code covers 100% of needs
3. **SRP**: Single file, single responsibility (version storage)
4. **DRY**: Version defined once, used everywhere
5. **NO-HACKS**: Clean, straightforward implementation
6. **Portable**: Works anywhere with bash (no external dependencies)
7. **Fast**: File read/write is instant
8. **Testable**: Easy to verify behavior
9. **Maintainable**: Clear, obvious code
10. **Extensible**: Easy to add features if needed (e.g., changelog, git tags)

### What We Give Up
- Advanced features (version comparison, ranges, etc.) - not needed
- IDE integration for version bumping - scripts are simple enough
- Type safety - acceptable trade-off for simplicity

### Future Proofing
If needs grow, we can:
- Migrate to structured format (JSON/TOML) without changing interface
- Add automation (CI/CD integration)
- Add git tagging to bump scripts
- Generate changelog based on version bumps

**All while keeping the simple file-based interface intact.**
