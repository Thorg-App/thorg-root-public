# Migration Order - Step-by-Step Sequence

## Overview

This document provides the exact order of operations for implementing the Java 21 upgrade. Follow these steps sequentially to minimize risk and ensure each change can be tested independently.

---

## Pre-Migration Checklist

- [ ] Ensure Java 21 is installed on development machine
- [ ] Verify current builds pass with Java 17
- [ ] Create feature branch: `java-21-upgrade-uniform`
- [ ] Stop all Gradle daemons: `./gradlew --stop`
- [ ] Have rollback plan ready (git revert)
- [ ] Communicate to team (if applicable)

---

## Phase 1: Gradle Configuration (Core Changes)

### Step 1.1: Update Version Catalog
**File**: `source/libraries/kotlin-mp/gradle/libs.versions.toml`

**Changes**:
1. Line 17: Change `jvm = "17"` to `jvm = "21"`
2. Line 143: Update comment about Lucene compatibility

**Commit Message**:
```
Update Gradle version catalog to Java 21

- Change jvm version from 17 to 21 in libs.versions.toml
- Update Lucene compatibility comment
- This change propagates to all modules via version catalog
```

**Verification**:
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew -q dependencies | grep -i "java"
./gradlew -q javaToolchains
```

**Expected**: Java 21 detected and used.

---

### Step 1.2: Update ThorgServer Build File
**File**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts`

**Changes**:
1. Line 87: `sourceCompatibility = JavaVersion.toVersion("21")`
2. Line 155: `languageVersion.set(JavaLanguageVersion.of(21))`

**Commit Message**:
```
Update thorgServer to Java 21 compatibility

- Set sourceCompatibility to Java 21
- Set toolchain languageVersion to 21
- Ensures thorgServer compiles with Java 21 bytecode
```

**Verification**:
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer
./gradlew clean compileKotlin
./build.sh
```

**Expected**: Build succeeds, JAR created.

---

### Step 1.3: Update Compose App Build Logic
**File**: `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.compose-app.gradle.kts`

**Changes**:
1. Lines 91-92: Change `VERSION_17` to `VERSION_21`

**Commit Message**:
```
Update Compose app build logic to Java 21

- Set sourceCompatibility and targetCompatibility to VERSION_21
- Ensures Compose apps compile with Java 21
```

**Verification**:
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew :composeApp:build
```

**Expected**: Compose app builds successfully.

---

### Step 1.4: Stop Gradle Daemons
**Critical step before first Java 21 build**:
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew --stop
```

**Why**: Gradle daemon started with Java 17 cannot be used for Java 21 builds. Must stop all daemons before switching.

---

### Step 1.5: Test Gradle Build
**Full build test**:
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean buildLibs --no-daemon  # First build without daemon
```

**Expected**: All libraries build successfully with Java 21.

**Note**: After first successful build, daemon will restart with Java 21 automatically.

**If successful, commit**:
```bash
git add source/libraries/kotlin-mp/gradle/libs.versions.toml
git add source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts
git add source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.compose-app.gradle.kts
git commit -m "Update Gradle configuration to Java 21

- Updated version catalog (libs.versions.toml)
- Updated thorgServer build file (hardcoded lines 87, 155)
- Updated Compose app build logic
- All modules now compile with Java 21 bytecode"
```

---

## Phase 2: Shell Scripts & Environment

### Step 2.1: Update Java Module Default
**File**: `shell/env/modules/java.sh`

**Changes**:
1. Line 1: `export THORG_DEFAULT_JAVA_VERSION=21`
2. Lines 63-64: Add "21" to `SUPPORTED_VERSIONS` array

**Commit Message**:
```
Set Java 21 as default version in java.sh

- Updated THORG_DEFAULT_JAVA_VERSION to 21
- Added 21 to SUPPORTED_VERSIONS array
- Developers now get Java 21 by default
```

**Verification**:
```bash
source ${THORG_ROOT}/shell/env/modules/java.sh
java.set_version 21
java -version
```

**Expected**: Java 21 selected, version command shows 21.x.

---

### Step 2.2: Update Java Verification Script
**File**: `shell/scripts/_verify_and_set_java_env_variables.sh`

**Changes**:
1. Lines 21-29: Update comment and reorder checks (Java 21 first)

**Commit Message**:
```
Prioritize Java 21 in verification script

- Java 21 now checked first
- Updated comments to reflect Java 21 as primary version
- Older versions still checked for backward compatibility
```

**Verification**:
```bash
${THORG_ROOT}/shell/scripts/_verify_and_set_java_env_variables.sh
```

**Expected**: Script completes successfully, Java 21 check passes first.

---

### Step 2.3: Commit Shell Script Changes
```bash
git add shell/env/modules/java.sh
git add shell/scripts/_verify_and_set_java_env_variables.sh
git commit -m "Update shell scripts to use Java 21 as default

- Set THORG_DEFAULT_JAVA_VERSION=21
- Prioritize Java 21 in verification checks
- Maintain backward compatibility with Java 17/11/8"
```

---

## Phase 3: Jenkins Configuration

### Step 3.1: Update Jenkins Environment Source
**File**: `source/tools/jenkins/pipeline/_jenkins_env_source.sh`

**Changes**:
1. Line 26: Add `export JAVA_21_HOME=${HOME:?}/symlinks/JAVA_21_HOME`
2. Line 41: Change to `export JAVA_HOME="${JAVA_21_HOME:?}"`
3. Line 40: Update comment

**Commit Message**:
```
Configure Jenkins to use Java 21 as default

- Added JAVA_21_HOME environment variable
- Set JAVA_HOME to point to JAVA_21_HOME
- Updated comment to reflect Java 21 as default
```

**Verification**:
```bash
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh
echo $JAVA_HOME
echo $JAVA_21_HOME
```

**Expected**: JAVA_HOME points to JAVA_21_HOME.

---

### Step 3.2: Update Symlink Setup
**File**: `source/tools/jenkins/setup/setup-symlink.sh`

**Changes**:
1. Line 45: Add `_make_java_symlink_based_off_env_variable JAVA_21_HOME`

**Commit Message**:
```
Add Java 21 symlink creation to setup script

- Create symlink for JAVA_21_HOME
- Maintains symlinks for older Java versions
```

**Verification**:
```bash
${THORG_ROOT}/source/tools/jenkins/setup/setup-symlink.sh
ls -la ~/symlinks/ | grep JAVA
```

**Expected**: JAVA_21_HOME symlink created.

---

### Step 3.3: Update Prerequisites Verification
**File**: `source/tools/jenkins/setup/verify-prerequisites.sh`

**Changes**:
1. Line 33: Change recommendation to `openjdk@21`

**Commit Message**:
```
Update Jenkins prerequisites to recommend Java 21

- Changed installation recommendation from openjdk@17 to openjdk@21
- Reflects new Java 21 requirement
```

---

### Step 3.4: Commit Jenkins Changes
```bash
git add source/tools/jenkins/pipeline/_jenkins_env_source.sh
git add source/tools/jenkins/setup/setup-symlink.sh
git add source/tools/jenkins/setup/verify-prerequisites.sh
git commit -m "Update Jenkins configuration for Java 21

- Configure Jenkins environment to use Java 21
- Add JAVA_21_HOME symlink creation
- Update prerequisites to recommend Java 21 installation"
```

---

## Phase 4: Docker Environment

### Step 4.1: Verify Docker Java Default
**Action**: Skip changes - Docker files do not set JAVA_HOME

**Verification**:
```bash
# Check current Docker Java version (if container running)
docker exec <container> java -version
```

**Expected**: Java 21 (temurin-21-jdk is last installed in Dockerfile)

**If Java 21 is not default**: Can add JAVA_HOME to devcontainer.json later as needed

---

## Phase 5: Documentation Updates

### Step 5.1: Update README (If Exists)
**Files to check**:
- `${THORG_ROOT}/README.md`
- `${THORG_ROOT}/source/libraries/kotlin-mp/README.md`
- `${THORG_ROOT}/source/app/thorg-vscode/README.md`

**Update**:
- Change Java version requirements from 17 to 21
- Update installation instructions
- Update prerequisites

**Commit Message**:
```
Update documentation to reflect Java 21 requirement

- Changed all Java version references from 17 to 21
- Updated installation instructions
- Updated prerequisites in README files
```

---

### Step 5.2: Update CLAUDE.md Files
**Files to update**:
- `${THORG_ROOT}/CLAUDE.md` (if it mentions Java version)
- `${THORG_ROOT}/source/libraries/kotlin-mp/CLAUDE.md`

**Search for Java 17 references**:
```bash
rg -l "java.*17|jdk.*17" --glob "CLAUDE.md" ${THORG_ROOT}
```

**Update any found references**.

---

### Step 5.3: Update Dendron Notes (If Needed)
**Files mentioned in grep results**:
- `dendron_notes/thorg-vault/t.doc.internal.tools.intellij.troubleshooting.*.md`

**Search**:
```bash
rg -l "java.*17" --glob "*.md" ${THORG_ROOT}/dendron_notes/thorg-vault
```

**Update**: Change examples to use Java 21 paths.

**Note**: Keep historical references (e.g., "upgraded from Java 17 to 21").

---

### Step 5.4: Commit Documentation
```bash
git add README.md CLAUDE.md
git add source/*/README.md source/*/CLAUDE.md
git add dendron_notes/thorg-vault/*.md
git commit -m "Update documentation for Java 21 requirement

- Updated all README files
- Updated CLAUDE.md files
- Updated Dendron notes with Java 21 examples
- Kept historical references for context"
```

---

## Phase 6: Final Verification

### Step 6.1: Run Full Test Suite
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp

# Clean build
./gradlew clean

# Build all libraries
./gradlew buildLibs

# Run unit tests
./gradlew jvmTest

# Run integration tests (if time permits)
export ASGARD_RUN_INTEG_TESTS=true
./gradlew jvmTest
```

**Expected**: All tests pass.

---

### Step 6.2: Test VSCode Extension
```bash
cd ${THORG_ROOT}/source/app/thorg-vscode

# Build server and copy
./build_server_and_copy.sh

# Compile extension
./compile.sh

# Run tests
npm run test
```

**Expected**: Extension builds and all tests pass.

---

### Step 6.3: Test Jenkins Pipeline (On Jenkins Machine)
```bash
# Source Jenkins environment
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh

# Verify Java 21
java -version
echo $JAVA_HOME

# Run environment check
${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_check.sh

# Run build
${THORG_ROOT}/source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh
```

**Expected**: Jenkins builds successfully with Java 21.

---

### Step 6.4: Test Docker Container
```bash
cd ${THORG_ROOT}/submodules/claude-code-docker

# Build Docker image
docker build -t thorg-dev:java21-test .devcontainer/

# Run container
docker run -it --rm thorg-dev:java21-test bash

# Inside container
java -version  # Should show 21.x
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew buildLibs
```

**Expected**: Docker builds and runs successfully.

---

## Phase 7: Code Review & Merge

### Step 7.1: Create Summary Commit (If Needed)
If changes are spread across many commits, create a summary:

```bash
git log --oneline origin/master..HEAD > /tmp/java21-commits.txt
cat /tmp/java21-commits.txt

# Optional: Squash commits for cleaner history
git rebase -i origin/master
```

---

### Step 7.2: Push to Remote
```bash
git push origin java-21-upgrade-uniform
```

---

### Step 7.3: Create Pull Request
**Title**: "Upgrade Java to version 21 uniformly across codebase"

**Description**:
```markdown
## Summary
Upgrades Java from version 17 to version 21 uniformly across the Thorg codebase.

## Changes
- Updated Gradle version catalog to Java 21
- Updated build.gradle.kts files for Java 21 compatibility
- Updated shell scripts to use Java 21 as default
- Updated Jenkins configuration for Java 21
- Updated Docker environment to use Java 21
- Updated documentation

## Testing
- ✅ All Gradle builds pass with Java 21
- ✅ Unit tests pass (jvmTest)
- ✅ Integration tests pass (ASGARD_RUN_INTEG_TESTS=true)
- ✅ ThorgServer builds and runs
- ✅ VSCode extension compiles
- ✅ Jenkins pipeline completes successfully
- ✅ Docker container works

## Related Work
- Prerequisite: VSCode extension MIN_JAVA_VERSION already updated to 21
- Prerequisite: Docker already has Java 21 installed
- Future: Can upgrade Lucene to 10.x (currently on 9.x)

## Rollback Plan
Single git revert if issues arise. Java 17 remains available.
```

---

## Phase 8: Post-Merge Actions

### Step 8.1: Monitor Jenkins Builds
- Watch next few Jenkins builds
- Verify they use Java 21
- Check for any version-related warnings

### Step 8.2: Notify Team
Send message to team:
```
Java 21 upgrade is complete and merged. Please:
1. Pull latest changes from master
2. Ensure you have Java 21 installed
3. Set JAVA_21_HOME and JAVA_HOME
4. Re-source your environment: source ${THORG_ROOT}/shell/env/thorg-env.sh
5. Rebuild: ./gradlew clean buildLibs

If you encounter issues, see migration guide in .ai_out/java-21-upgrade-uniform/
```

### Step 8.3: Update Onboarding Documentation
- Add Java 21 requirement to new developer setup guide
- Update environment setup instructions
- Add troubleshooting tips for Java 21

---

## Rollback Procedure (If Needed)

### If Issues Arise Post-Merge

```bash
# 1. Identify the merge commit
git log --oneline | grep -i "java 21"

# 2. Revert the merge
git revert -m 1 <merge-commit-sha>

# 3. Push revert
git push origin master

# 4. Restore Java 17 environment
export JAVA_HOME=$JAVA_17_HOME
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh

# 5. Rebuild
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean buildLibs

# 6. Investigate issue
# - What failed?
# - Why did it fail?
# - How to fix before re-attempting?
```

---

## Timeline Estimate

| Phase | Tasks | Time Estimate | Can Parallelize? |
|-------|-------|---------------|------------------|
| Phase 1: Gradle | 4 steps | 30-45 min | No |
| Phase 2: Shell Scripts | 3 steps | 15-20 min | No |
| Phase 3: Jenkins | 4 steps | 20-30 min | Partially |
| Phase 4: Docker | 2 steps | 10-15 min | Yes |
| Phase 5: Documentation | 4 steps | 30-45 min | Yes |
| Phase 6: Verification | 4 steps | 45-60 min | Partially |
| Phase 7: PR & Review | 3 steps | 15-30 min | No |
| **Total** | **24 steps** | **2.5-4 hours** | |

**Note**: Timeline assumes familiarity with codebase and no major issues encountered.

---

## Success Criteria

After migration is complete:
- [ ] All Gradle builds use Java 21
- [ ] All tests pass
- [ ] Jenkins builds with Java 21
- [ ] Docker uses Java 21
- [ ] Documentation updated
- [ ] Team notified
- [ ] No regressions detected
- [ ] Builds are stable for 1 week

**If all criteria met**: Migration successful! 🎉
