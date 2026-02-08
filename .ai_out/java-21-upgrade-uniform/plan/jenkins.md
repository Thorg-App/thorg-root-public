# Jenkins Configuration Changes

## Overview

Jenkins runs on **macOS** and uses **Homebrew** for package management. The current setup supports Java 8, 11, and 17. We need to add Java 21 and make it the default.

---

## Files to Modify

### 1. Jenkins Environment Source
**File**: `source/tools/jenkins/pipeline/_jenkins_env_source.sh`

#### Lines 24-28: Add JAVA_21_HOME
```bash
# BEFORE
export JAVA_17_HOME=${HOME:?}/symlinks/JAVA_17_HOME
export JAVA_11_HOME=${HOME:?}/symlinks/JAVA_11_HOME
export JAVA_8_HOME=${HOME:?}/symlinks/JAVA_8_HOME

# AFTER
export JAVA_21_HOME=${HOME:?}/symlinks/JAVA_21_HOME
export JAVA_17_HOME=${HOME:?}/symlinks/JAVA_17_HOME
export JAVA_11_HOME=${HOME:?}/symlinks/JAVA_11_HOME
export JAVA_8_HOME=${HOME:?}/symlinks/JAVA_8_HOME
```

#### Lines 40-41: Update Default JAVA_HOME
```bash
# BEFORE
# Start with 17 so we don't compile for 21 or later accidentally.
export JAVA_HOME="${JAVA_17_HOME:?}"

# AFTER
# Use Java 21 as the default version for all builds
export JAVA_HOME="${JAVA_21_HOME:?}"
```

---

### 2. Jenkins Environment Check
**File**: `source/tools/jenkins/pipeline/_jenkins_env_check.sh`

**Note**: This script sources `_verify_and_set_java_env_variables.sh`, so changes there will propagate here.

**Action**: No direct changes needed (inherits from verification script).

---

### 3. Java Environment Variables Script
**File**: `shell/scripts/_verify_and_set_java_env_variables.sh`

#### Lines 21-29: Add Java 21 Check
```bash
# BEFORE
# Historically needed Java 8 for custom Lucene 7.3.0 build (no longer needed).
# We prioritize using Java 17 for multiplatform libraries, the mobile app, and desktop JVM packages.
main(){
  check_java_home_exists_for_version_or_abort 8 "/Users/${USER:?}/Library/Java/JavaVirtualMachines/corretto-1.8.0_372/Contents/Home/"
  check_java_home_exists_for_version_or_abort 11 "/opt/homebrew/opt/openjdk@11/"
  check_java_home_exists_for_version_or_abort 17 "/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home"
}

# AFTER
# Java 21 is now the primary version for all builds.
# Older versions (8, 11, 17) remain available for compatibility if needed.
main(){
  check_java_home_exists_for_version_or_abort 21 "/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home"
  check_java_home_exists_for_version_or_abort 17 "/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home"
  check_java_home_exists_for_version_or_abort 11 "/opt/homebrew/opt/openjdk@11/"
  check_java_home_exists_for_version_or_abort 8 "/Users/${USER:?}/Library/Java/JavaVirtualMachines/corretto-1.8.0_372/Contents/Home/"
}
```

**Note**: We keep checks for older versions for now, but prioritize Java 21.

---

### 4. Java Module (Shell Environment)
**File**: `shell/env/modules/java.sh`

#### Line 1: Update Default Version
```bash
# BEFORE
export THORG_DEFAULT_JAVA_VERSION=17

# AFTER
export THORG_DEFAULT_JAVA_VERSION=21
```

#### Lines 63-64: Add Java 21 to Supported Versions
```bash
# BEFORE
_set_java_home() {
  local SUPPORTED_VERSIONS=("8" "1.8" "11" "17")

# AFTER
_set_java_home() {
  local SUPPORTED_VERSIONS=("8" "1.8" "11" "17" "21")
```

---

### 5. Setup Symlink Script
**File**: `source/tools/jenkins/setup/setup-symlink.sh`

#### Lines 42-48: Add Java 21 Symlink
```bash
# BEFORE
main() {
  _make_symlink_for_jenkins_home_to_see_it_in_out_dir

  _make_java_symlink_based_off_env_variable JAVA_17_HOME
  _make_java_symlink_based_off_env_variable JAVA_11_HOME
  _make_java_symlink_based_off_env_variable JAVA_8_HOME
}

# AFTER
main() {
  _make_symlink_for_jenkins_home_to_see_it_in_out_dir

  _make_java_symlink_based_off_env_variable JAVA_21_HOME
  _make_java_symlink_based_off_env_variable JAVA_17_HOME
  _make_java_symlink_based_off_env_variable JAVA_11_HOME
  _make_java_symlink_based_off_env_variable JAVA_8_HOME
}
```

---

### 6. Prerequisites Verification
**File**: `source/tools/jenkins/setup/verify-prerequisites.sh`

#### Lines 33-34: Update Recommendation
```bash
# BEFORE
  echo -e "${YELLOW:?}Please install Java using: brew install openjdk@17${NC:?}"

# AFTER
  echo -e "${YELLOW:?}Please install Java using: brew install openjdk@21${NC:?}"
```

**Note**: This is just the recommendation message, not a hard requirement.

---

## Mac-Specific Installation

### Install Java 21 via Homebrew

```bash
# Install Temurin (Eclipse Adoptium) Java 21
brew install --cask temurin@21

# Verify installation
/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home/bin/java -version
```

Expected output:
```
openjdk version "21.0.x" 2024-xx-xx LTS
OpenJDK Runtime Environment Temurin-21.0.x+x (build 21.0.x+x-LTS)
OpenJDK 64-Bit Server VM Temurin-21.0.x+x (build 21.0.x+x-LTS, mixed mode, sharing)
```

### Set JAVA_21_HOME for Local Development

```bash
# Add to ~/.zshrc or ~/.bash_profile
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME
```

### Alternative: Homebrew OpenJDK
```bash
# If using Homebrew's openjdk instead of Temurin
brew install openjdk@21

# Symlink for system Java wrappers
sudo ln -sfn /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk

export JAVA_21_HOME=/opt/homebrew/opt/openjdk@21
```

---

## Jenkins Pipeline Updates

### Repository Initialization
**File**: `source/tools/jenkins/pipeline/repo_init/jenkins_init_repository.sh`

**Action**: Verify it sources `_jenkins_env_source.sh` correctly. No changes expected.

### Build Scripts

**Expected behavior after changes**:
1. Jenkins sources `_jenkins_env_source.sh`
2. `JAVA_HOME` points to `JAVA_21_HOME`
3. All builds use Java 21 by default
4. Gradle picks up Java 21 from `JAVA_HOME`

---

## Testing Strategy

### 1. Local Mac Environment Test
```bash
# Source the Jenkins environment
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh

# Verify JAVA_HOME
echo $JAVA_HOME
# Expected: /Users/username/symlinks/JAVA_21_HOME -> /Library/Java/.../temurin-21.jdk/Contents/Home

# Verify java version
java -version
# Expected: openjdk version "21.0.x"

# Test symlink creation
${THORG_ROOT}/source/tools/jenkins/setup/setup-symlink.sh

# Verify symlink
ls -la ~/symlinks/JAVA_21_HOME
```

### 2. Jenkins Build Test
```bash
# From Jenkins workspace
cd ${THORG_ROOT}

# Run environment check
./source/tools/jenkins/pipeline/_jenkins_env_check.sh

# Run Kotlin build
./source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh
```

### 3. Fallback Test
```bash
# Verify older Java versions still work if needed
source ${THORG_ROOT}/shell/env/modules/java.sh
java.set_version 17
java -version  # Should show Java 17

java.set_version 21
java -version  # Should show Java 21
```

---

## Migration Checklist for Jenkins Machine

### Pre-Migration
- [ ] Backup current Jenkins configuration
- [ ] Document current JAVA_HOME settings
- [ ] Verify disk space for Java 21 installation

### Installation
- [ ] Install Java 21 via Homebrew
- [ ] Verify Java 21 installation
- [ ] Set JAVA_21_HOME environment variable

### Configuration
- [ ] Update `_jenkins_env_source.sh`
- [ ] Update `_verify_and_set_java_env_variables.sh`
- [ ] Update `java.sh`
- [ ] Update `setup-symlink.sh`
- [ ] Run symlink setup script

### Verification
- [ ] Source Jenkins environment
- [ ] Verify JAVA_HOME points to Java 21
- [ ] Run `java -version` (should show 21.x)
- [ ] Run environment check script
- [ ] Test build on Jenkins

---

## Rollback Plan

If Jenkins builds fail after Java 21 migration:

```bash
# Quick rollback to Java 17
export JAVA_HOME=${JAVA_17_HOME}

# Or modify _jenkins_env_source.sh temporarily
# Line 41: export JAVA_HOME="${JAVA_17_HOME:?}"
```

**Note**: Git revert will restore all scripts to Java 17 state.

---

## Post-Migration Validation

### Validate Environment
```bash
# 1. Check all Java homes are set
env | grep JAVA.*HOME | sort

# Expected output:
# JAVA_8_HOME=/Users/.../symlinks/JAVA_8_HOME
# JAVA_11_HOME=/Users/.../symlinks/JAVA_11_HOME
# JAVA_17_HOME=/Users/.../symlinks/JAVA_17_HOME
# JAVA_21_HOME=/Users/.../symlinks/JAVA_21_HOME
# JAVA_HOME=/Users/.../symlinks/JAVA_21_HOME
```

### Validate Builds
```bash
# 2. Run sanity check
./source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh

# 3. Run full build
./source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh

# 4. Check build artifacts
ls -lh ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build/libs/
```

---

## Known Issues & Solutions

### Issue: JAVA_21_HOME Not Found on Jenkins Machine
**Symptom**: Warning message "Java path '/Library/Java/.../temurin-21.jdk' does not exist"

**Solution**:
```bash
# Install Java 21
brew install --cask temurin@21

# Or for Homebrew OpenJDK
brew install openjdk@21
```

### Issue: Symlink Creation Fails
**Symptom**: "Source does not exist" error from setup-symlink.sh

**Solution**:
```bash
# Ensure JAVA_21_HOME is set before running symlink script
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
./source/tools/jenkins/setup/setup-symlink.sh
```

### Issue: Build Uses Wrong Java Version
**Symptom**: Build shows Java 17 instead of Java 21

**Solution**:
```bash
# Check JAVA_HOME
echo $JAVA_HOME

# Re-source environment
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh

# Verify
java -version
```

---

## Documentation Updates

### Files to Update References
1. `dendron_notes/thorg-vault/t.doc.internal.tools.intellij.troubleshooting.android-gradle-plugin-requires-java-X-to-run-you-are-currently-using-java-Y.md`
   - Update to mention Java 21 requirement

2. `dendron_notes/thorg-vault/t.doc.internal.tools.intellij.troubleshooting.JAVA_HOME_invalid.md`
   - Update examples to use Java 21 paths

3. Jenkins setup documentation (if exists)
   - Update Java version requirements
   - Update installation instructions

---

## Summary

| Component | Changes | Complexity |
|-----------|---------|------------|
| _jenkins_env_source.sh | 3 lines | LOW |
| _verify_and_set_java_env_variables.sh | 2 lines | LOW |
| java.sh | 2 lines | LOW |
| setup-symlink.sh | 1 line | LOW |
| verify-prerequisites.sh | 1 line | LOW |
| **Total** | **9 lines** | **LOW** |

**Additional Requirement**: Install Java 21 on Jenkins Mac machine via Homebrew.

**Risk**: LOW - All changes are additive. Java 17 remains available for rollback.
