# Environment & Shell Scripts Changes

## Overview

Shell scripts need updates to support Java 21 as the primary version while maintaining backward compatibility for developer environments.

---

## Core Environment Files

### 1. Java Module
**File**: `shell/env/modules/java.sh`

Already covered in jenkins.md, but key changes:

#### Line 1: Default Version
```bash
export THORG_DEFAULT_JAVA_VERSION=21
```

#### Lines 63-64: Supported Versions
```bash
local SUPPORTED_VERSIONS=("8" "1.8" "11" "17" "21")
```

**Impact**:
- Developers get Java 21 by default
- Can still switch to older versions if needed
- `java.set_version 21` works correctly

---

### 2. Java Verification Script
**File**: `shell/scripts/_verify_and_set_java_env_variables.sh`

Already covered in jenkins.md, key change:

```bash
main(){
  check_java_home_exists_for_version_or_abort 21 "/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home"
  check_java_home_exists_for_version_or_abort 17 "/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home"
  check_java_home_exists_for_version_or_abort 11 "/opt/homebrew/opt/openjdk@11/"
  check_java_home_exists_for_version_or_abort 8 "/Users/${USER:?}/Library/Java/JavaVirtualMachines/corretto-1.8.0_372/Contents/Home/"
}
```

**Impact**:
- Java 21 checked first (primary version)
- Script exits if Java 21 not found
- Clear error message with expected path

---

## Docker Environment

### 1. Dockerfile (Already Has Java 21)
**File**: `submodules/claude-code-docker/.devcontainer/Dockerfile`

**Line 12**:
```dockerfile
apt install -y temurin-8-jdk temurin-11-jdk temurin-17-jdk temurin-21-jdk
```

**Status**: ✅ No change needed - Java 21 already installed

---

### 2. Docker Entrypoint
**File**: `submodules/claude-code-docker/.devcontainer/docker-entrypoint.sh`

**Status**: File does not exist or does not set JAVA_HOME.

**Action**: No change needed.

---

### 3. Dev Container Configuration
**File**: `submodules/claude-code-docker/.devcontainer/devcontainer.json`

**Status**: File does not exist or does not set JAVA_HOME.

**Action**: No change needed.

**Note**: Docker will use system default Java. Since temurin-21-jdk is installed last in Dockerfile (line 12), it will likely be the default. Verify after implementation if needed.

---

## Developer Environment Setup

### Mac/Linux Differences

#### Mac (via Homebrew)
```bash
# Install Java 21
brew install --cask temurin@21

# Set environment (add to ~/.zshrc or ~/.bash_profile)
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME
export PATH=$JAVA_HOME/bin:$PATH
```

#### Linux (Debian/Ubuntu)
```bash
# Using Adoptium repository (like Docker)
wget -O - https://packages.adoptium.net/artifactory/api/gpg/key/public | sudo apt-key add -
echo "deb https://packages.adoptium.net/artifactory/deb $(lsb_release -sc) main" | sudo tee /etc/apt/sources.list.d/adoptium.list
sudo apt update
sudo apt install temurin-21-jdk

# Set environment (add to ~/.bashrc)
export JAVA_21_HOME=/usr/lib/jvm/temurin-21-jdk-amd64
export JAVA_HOME=$JAVA_21_HOME
export PATH=$JAVA_HOME/bin:$PATH
```

#### Amazon Linux (for Jenkins)
```bash
# Via alternatives system
sudo amazon-linux-extras install java-openjdk21

# Or manual install
# Download from Adoptium, extract, set JAVA_21_HOME
```

---

## Shell Function Updates

### java.set_version Function

**File**: `shell/env/modules/java.sh`

**Current behavior**:
- Supports versions: 8, 11, 17
- Uses `_set_java_home` helper

**Updated behavior**:
- Add support for version 21
- Make 21 the default

**Already covered above**, but testing:
```bash
# Test version switching
source ${THORG_ROOT}/shell/env/modules/java.sh

java.set_version 21
java -version  # Should show 21.x

java.set_version 17
java -version  # Should show 17.x (if needed)

java.set_version 21
java -version  # Should show 21.x again
```

---

## Thorg Server Scripts

### 1. Build Script
**File**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.sh`

**Likely contains**: References to Java 17

**Search for**:
```bash
grep -n "17\|JAVA" ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.sh
```

**Update if needed**: Change any hardcoded Java 17 references to Java 21.

---

### 2. Run Script
**File**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/_run_with_config_file.sh`

**Check for**: Any Java version checks or JAVA_HOME setup.

**Likely**: Uses whatever `java` is in PATH (should work automatically once JAVA_HOME is updated).

---

### 3. Clean Script
**File**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/clean.sh`

**Action**: Unlikely to have Java version dependencies. Verify with:
```bash
grep -i "java" ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/clean.sh
```

---

## VSCode Extension Scripts

### 1. Build Server and Copy Script
**File**: `source/app/thorg-vscode/build_server_and_copy.sh`

**Check for**: Any Java version checks or references.

**Likely**: Uses Gradle which will pick up Java 21 from JAVA_HOME.

---

### 2. Compile Script
**File**: `source/app/thorg-vscode/compile.sh`

**Action**: Verify it doesn't have hardcoded Java 17 references.

---

## Environment Variable Initialization

### Thorg Environment Script
**File**: `shell/env/thorg-env.sh`

**Check for**:
- JAVA_HOME initialization
- Java version checks
- Module loading

**Likely**: Sources `java.sh` module, which we're already updating.

---

## Testing Developer Environment

### Fresh Setup Test (Mac)
```bash
# 1. Install Java 21
brew install --cask temurin@21

# 2. Clone repository
git clone <repo> thorg-test
cd thorg-test

# 3. Set environment
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME

# 4. Source Thorg environment
source ${THORG_ROOT}/shell/env/thorg-env.sh

# 5. Verify
java -version  # Should show 21.x
echo $JAVA_HOME  # Should point to Java 21

# 6. Build
cd source/libraries/kotlin-mp
./gradlew clean buildLibs
```

### Fresh Setup Test (Docker)
```bash
# 1. Build Docker image
cd submodules/claude-code-docker
./docker-standup.sh

# 2. Inside container
java -version  # Should show 21.x
echo $JAVA_HOME  # Should point to /usr/lib/jvm/temurin-21-jdk-amd64

# 3. Build
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean buildLibs
```

---

## Documentation for Developers

### README Updates (if exists)

**Add to Prerequisites**:
```markdown
## Prerequisites

- Java 21 (Temurin/Adoptium recommended)
  - Mac: `brew install --cask temurin@21`
  - Linux: See [Adoptium installation guide](https://adoptium.net/installation/)
  - Set `JAVA_21_HOME` environment variable

- Node.js 20+
- npm or yarn
```

### Setup Guide Updates

**Update environment setup**:
```markdown
## Environment Setup

1. Install Java 21
2. Set environment variables:
   ```bash
   export JAVA_21_HOME=/path/to/temurin-21.jdk/Contents/Home
   export JAVA_HOME=$JAVA_21_HOME
   export PATH=$JAVA_HOME/bin:$PATH
   ```
3. Verify: `java -version` (should show 21.x)
4. Source Thorg environment: `source ${THORG_ROOT}/shell/env/thorg-env.sh`
```

---

## Troubleshooting Common Issues

### Issue: JAVA_HOME Not Set
**Symptom**: Build fails with "JAVA_HOME not found"

**Solution**:
```bash
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME
```

### Issue: Wrong Java Version in PATH
**Symptom**: `java -version` shows Java 17 but JAVA_HOME is Java 21

**Solution**:
```bash
# Ensure JAVA_HOME/bin is first in PATH
export PATH=$JAVA_HOME/bin:$PATH
```

### Issue: Gradle Uses Wrong Java
**Symptom**: Gradle builds with Java 17 instead of Java 21

**Solution**:
```bash
# Check Gradle's Java
./gradlew -q javaToolchains

# Override if needed
export JAVA_HOME=$JAVA_21_HOME
./gradlew clean build --no-daemon
```

### Issue: Docker Container Has Wrong JAVA_HOME
**Symptom**: Inside Docker, Java 21 is installed but JAVA_HOME points to Java 17

**Solution**:
- Update `docker-entrypoint.sh` to set `JAVA_HOME=/usr/lib/jvm/temurin-21-jdk-amd64`
- Or update `devcontainer.json` with correct `JAVA_HOME` environment variable

---

## Files Search Strategy

### Find All Shell Scripts with Java References
```bash
# Find scripts that mention Java
rg -l "JAVA|java.set_version|jdk|jre" \
  --glob "*.sh" \
  ${THORG_ROOT}/shell \
  ${THORG_ROOT}/source/tools \
  ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm

# Find hardcoded version 17 references
rg -n "17" --glob "*.sh" | grep -i java

# Find JAVA_HOME assignments
rg -n "JAVA_HOME=" --glob "*.sh"
```

---

## Summary of Environment Changes

| File | Changes | Type |
|------|---------|------|
| java.sh | 2 lines | Config |
| _verify_and_set_java_env_variables.sh | 5 lines | Priority order |
| docker-entrypoint.sh | 0 lines | No changes (file doesn't set JAVA_HOME) |
| devcontainer.json | 0 lines | No changes (file doesn't set JAVA_HOME) |
| thorgServer/build.sh | TBD | Verification needed |
| README/docs | Multiple | Documentation |

**Complexity**: LOW
- Most changes are configuration updates
- Docker already has Java 21 installed (will use system default)
- Shell scripts use existing patterns

**Risk**: LOW
- Changes are backward compatible
- Older Java versions remain available
- Docker will likely default to Java 21 (last installed in Dockerfile)

---

## Next Steps After Implementation

1. Update developer onboarding documentation
2. Create migration guide for existing developers
3. Update CI/CD documentation
4. Test on fresh Mac and Linux installations
5. Verify Docker container works correctly
