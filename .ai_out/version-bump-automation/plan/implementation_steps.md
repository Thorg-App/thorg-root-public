# Implementation Steps - version-bump-automation

## Step 1: Create version.txt

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/version.txt`

**Content**:
```
0.0.1
```

**Notes**:
- Single line with semver version
- Newline at end of file (POSIX standard)
- Starting at 0.0.1 (patch version 1 in pre-1.0 development)

---

## Step 2: Create version_bump.sh

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/version_bump.sh`

**Implementation**:
```bash
#!/usr/bin/env bash
set -euo pipefail

# Get bump type from argument
BUMP_TYPE="${1:-}"

# Validate bump type argument
if [[ ! "${BUMP_TYPE}" =~ ^(patch|minor|major)$ ]]; then
  echo "ERROR: Invalid or missing bump type: '${BUMP_TYPE}'" >&2
  echo "Usage: $0 <patch|minor|major>" >&2
  echo "" >&2
  echo "Examples:" >&2
  echo "  $0 patch  # 0.0.1 -> 0.0.2" >&2
  echo "  $0 minor  # 0.0.1 -> 0.1.0" >&2
  echo "  $0 major  # 0.0.1 -> 1.0.0" >&2
  exit 1
fi

# Get script directory (where version.txt lives)
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERSION_FILE="${SCRIPT_DIR}/version.txt"

# Validate version file exists
if [[ ! -f "${VERSION_FILE}" ]]; then
  echo "ERROR: version.txt not found at ${VERSION_FILE}" >&2
  exit 1
fi

# Read current version
CURRENT_VERSION=$(cat "${VERSION_FILE}")

# Validate version format (MAJOR.MINOR.PATCH)
if ! [[ "${CURRENT_VERSION}" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  echo "ERROR: Invalid version format in ${VERSION_FILE}: ${CURRENT_VERSION}" >&2
  echo "Expected format: MAJOR.MINOR.PATCH (e.g., 0.0.1)" >&2
  exit 1
fi

# Extract version components
MAJOR="${BASH_REMATCH[1]}"
MINOR="${BASH_REMATCH[2]}"
PATCH="${BASH_REMATCH[3]}"

# Bump version based on type
case "${BUMP_TYPE}" in
  patch)
    NEW_PATCH=$((PATCH + 1))
    NEW_VERSION="${MAJOR}.${MINOR}.${NEW_PATCH}"
    ;;
  minor)
    NEW_MINOR=$((MINOR + 1))
    NEW_VERSION="${MAJOR}.${NEW_MINOR}.0"
    ;;
  major)
    NEW_MAJOR=$((MAJOR + 1))
    NEW_VERSION="${NEW_MAJOR}.0.0"
    ;;
esac

# Atomic write: write to temp file, then move
TEMP_FILE="${VERSION_FILE}.tmp"
echo "${NEW_VERSION}" > "${TEMP_FILE}"
mv "${TEMP_FILE}" "${VERSION_FILE}"

echo "Version bumped (${BUMP_TYPE}): ${CURRENT_VERSION} -> ${NEW_VERSION}"
```

**Permissions**: `chmod +x version_bump.sh`

**Key Features**:
- Single script handles all three bump types (patch, minor, major)
- Validates bump type argument with clear usage message
- Validates version file existence and format
- Uses regex to extract version components
- Atomic write (temp file + move)
- Clear error messages with examples
- Exit codes: 0 on success, 1 on error
- DRY: Zero code duplication

---

## Step 3: Modify build.gradle.kts

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts`

**Change**: Replace line 12

**From**:
```kotlin
version = "0.1"
```

**To**:
```kotlin
// Version managed in version.txt - use version_bump.sh to update
version = file("version.txt").readText().trim()
```

**Notes**:
- Comment explains version management approach
- `.trim()` removes any trailing whitespace/newlines
- Gradle will fail fast if file missing or has multiple lines

---

## Step 4: Verification Steps

### 4.1 Test Patch Bump
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Check initial version
cat version.txt  # Should show: 0.0.1

# Bump patch
./version_bump.sh patch
cat version.txt  # Should show: 0.0.2

# Bump again
./version_bump.sh patch
cat version.txt  # Should show: 0.0.3

# Reset for next test
echo "0.0.1" > version.txt
```

### 4.2 Test Minor Bump
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Ensure starting version
echo "0.0.5" > version.txt
cat version.txt  # Should show: 0.0.5

# Bump minor
./version_bump.sh minor
cat version.txt  # Should show: 0.1.0

# Bump again
./version_bump.sh minor
cat version.txt  # Should show: 0.2.0

# Reset
echo "0.0.1" > version.txt
```

### 4.3 Test Major Bump
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Ensure starting version
echo "0.5.3" > version.txt
cat version.txt  # Should show: 0.5.3

# Bump major
./version_bump.sh major
cat version.txt  # Should show: 1.0.0

# Bump again
./version_bump.sh major
cat version.txt  # Should show: 2.0.0

# Reset
echo "0.0.1" > version.txt
```

### 4.4 Test Gradle Integration
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp

# Verify version is picked up
./gradlew :thorgServer:properties | grep "version:"
# Should show: version: 0.0.1

# Test with bumped version
cd kotlin-jvm/thorgServer
./version_bump.sh patch
cd ../..
./gradlew :thorgServer:properties | grep "version:"
# Should show: version: 0.0.2

# Reset
cd kotlin-jvm/thorgServer
echo "0.0.1" > version.txt
```

### 4.5 Test Error Handling
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Test invalid bump type
./version_bump.sh invalid
# Should show error with usage message

# Test missing argument
./version_bump.sh
# Should show error with usage message

# Test invalid version format
echo "invalid" > version.txt
./version_bump.sh patch
# Should show error: "ERROR: Invalid version format in .../version.txt: invalid"

# Test missing file
mv version.txt version.txt.backup
./version_bump.sh patch
# Should show error: "ERROR: version.txt not found at .../version.txt"

# Restore
mv version.txt.backup version.txt
echo "0.0.1" > version.txt
```

### 4.6 Final Build Test
```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp

# Ensure clean state
echo "0.0.1" > kotlin-jvm/thorgServer/version.txt

# Build thorgServer
./gradlew :thorgServer:build

# Verify build artifact has correct version
# (Check build/libs/ for jar with version in name)
ls -la kotlin-jvm/thorgServer/build/libs/
# Should see files like: thorgServer-0.0.1.jar
```

---

## Step 5: Git Commit

After all verification passes, commit the changes:

```bash
cd /usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp

git add kotlin-jvm/thorgServer/version.txt
git add kotlin-jvm/thorgServer/version_bump.sh
git add kotlin-jvm/thorgServer/build.gradle.kts

# Commit with descriptive message
git commit -m "Implement version bump automation for thorgServer

- Move version from build.gradle.kts to version.txt
- Change version format from 0.1 to 0.0.1 (semver)
- Add version_bump.sh script (handles patch/minor/major bumps)
- Update build.gradle.kts to read version from version.txt

Generated with [Claude Code](https://claude.com/claude-code)

Co-Authored-By: Claude <noreply@anthropic.com>"
```

---

## Post-Implementation

### Documentation Updates
Consider updating these files (if they exist):
- `kotlin-jvm/thorgServer/README.md` - Document version bump process
- `CLAUDE.md` - Add note about version management approach

### Future Enhancements (NOT in scope)
- Auto-increment version in CI/CD pipeline
- Git tag creation after version bump
- Changelog generation based on version bumps
