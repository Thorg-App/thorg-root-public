# Java 21 Upgrade - Overview

## Goal

Upgrade Java version to 21 uniformly throughout the Thorg codebase, simplifying from multi-version support to a single, modern Java version.

## Current State Analysis

### What's Already Done
1. **VSCode Extension (TypeScript)**: ✅ MIN_JAVA_VERSION already updated to 21
   - Location: `source/app/thorg-vscode/thorg-core-ts/src/core/ThorgCoreConstants.ts`
   - Status: Complete (line 29: `const _MIN_JAVA_VERSION = 21;`)
   - Related work: `.ai_out/update-min-java-version-21/APPROVAL.md`

2. **Docker Environment**: ✅ Java 21 already installed
   - Location: `submodules/claude-code-docker/.devcontainer/Dockerfile`
   - Line 12: `apt install -y temurin-8-jdk temurin-11-jdk temurin-17-jdk temurin-21-jdk`
   - Related work: `.ai_out/plan/cache-for-docker-file.md`

3. **Lucene Upgrade**: ✅ Ready for Java 21
   - Currently on Lucene 9.12.3 (requires Java 11+)
   - Lucene 10.x upgrade blocked on Java 21 (approved plan exists)
   - Location: `.ai_out/lucene-upgrade-to-10.3.1/APPROVAL.md`

### What Still Needs Work

1. **Gradle Build Configuration**
   - `libs.versions.toml`: jvm = "17" (line 17)
   - Multiple build.gradle.kts files with Java 17 references
   - Kotlin toolchain configuration

2. **Jenkins CI/CD**
   - Environment setup scripts (Java 17 references)
   - Symlink creation for JAVA_HOME variants
   - Mac-specific brew installation

3. **Shell Scripts**
   - Java version validation scripts
   - Environment variable setup
   - Java version switching logic

4. **Documentation**
   - Comments referencing Java 17
   - Build instructions
   - Prerequisites

## High-Level Approach

### Phase 1: Core Configuration (Gradle)
Update version catalog and build files to use Java 21 as the single source of truth.

### Phase 2: Jenkins & CI/CD
Update Jenkins environment setup for Mac with brew-installed Java 21.

### Phase 3: Shell Scripts
Simplify shell scripts by removing multi-version support, keeping only Java 21.

### Phase 4: Docker (Minimal)
Update Docker setup to set JAVA_21_HOME as default (already has Java 21 installed).

### Phase 5: Documentation & Cleanup
Update all references, comments, and documentation.

## PARETO Analysis

### 80% Value (Focus Here)
1. Gradle version catalog (single source of truth)
2. Jenkins environment setup (enables CI/CD)
3. Core shell scripts (developer environment)
4. Build.gradle.kts files (actual compilation)

### 20% Value (Lower Priority)
1. Documentation updates
2. Comment updates
3. Test infrastructure cosmetic changes
4. Legacy script cleanup

## Key Principles

### Simplification Over Complexity
- REMOVE multi-version support logic
- REPLACE conditional version switching with single Java 21
- DELETE unused Java 8/11/17 setup code

### Backward Compatibility Not Required
- Thorg Server is packaged with each VSCode release
- No need to support older Java versions
- Clean break to Java 21

### Mac-Specific Considerations
- Jenkins runs on Mac with Homebrew
- Need to install Java 21 via brew if not present
- Update symlink setup for JAVA_21_HOME

## Success Criteria

1. ✅ All Gradle builds use Java 21 (no Java 17)
2. ✅ Jenkins can build with Java 21 on Mac
3. ✅ Docker environment uses Java 21 by default
4. ✅ Shell scripts validate/use Java 21 only
5. ✅ All tests pass with Java 21
6. ✅ No references to Java 8/11/17 as build targets (historical docs OK)

## Risk Mitigation

### Low Risk
- Java 21 is LTS (Long Term Support)
- Kotlin 2.1.20 supports Java 21
- Gradle 8.12 supports Java 21
- Lucene 9.12.3 supports Java 21

### Medium Risk
- Jenkins environment on Mac (need brew install)
- Shell script changes (need careful testing)
- Micronaut compatibility (likely OK, need to verify)

### Mitigation Strategy
- Test each phase incrementally
- Keep commits focused and reversible
- Verify builds after each major change
- Document any compatibility issues found

## Dependencies & Blockers

### None Identified
- All major dependencies support Java 21
- VSCode extension already requires Java 21
- Docker already has Java 21 installed

## Next Steps

Proceed to detailed planning for each phase:
1. Read `jenkins.md` for Jenkins-specific changes
2. Read `build-files.md` for Gradle configuration changes
3. Read `environment.md` for shell script changes
4. Read `testing.md` for test strategy
5. Read `migration-order.md` for step-by-step sequence
6. Read `risks.md` for detailed risk analysis
