# Testing Strategy - version-bump-automation

## Testing Objectives
1. Verify version bump script correctly increments versions for all three bump types
2. Validate error handling for edge cases (invalid arguments, malformed versions)
3. Ensure Gradle integration works correctly
4. Confirm atomic file operations prevent corruption

---

## Test Categories

### 1. Unit Tests (Script-Level)

#### 1.1 Version Bump Logic
**Test**: Script correctly increments for each bump type

| Bump Type | Input | Expected Output |
|-----------|-------|-----------------|
| patch | 0.0.1 | 0.0.2 |
| patch | 0.0.9 | 0.0.10 |
| patch | 1.2.99 | 1.2.100 |
| minor | 0.0.1 | 0.1.0 |
| minor | 0.9.5 | 0.10.0 |
| minor | 1.99.3 | 1.100.0 |
| major | 0.0.1 | 1.0.0 |
| major | 0.5.3 | 1.0.0 |
| major | 9.8.7 | 10.0.0 |

**Method**: Manual testing with `./version_bump.sh <type>` for various version values

#### 1.2 Input Validation
**Test**: Script rejects invalid inputs

| Test Case | Input | Expected Behavior |
|-----------|-------|-------------------|
| Missing argument | (no arg) | Error with usage message |
| Invalid bump type | "invalid" | Error with usage message |
| Missing file | (no version.txt) | Error: "version.txt not found" |
| Invalid format | "invalid" | Error: "Invalid version format" |
| Wrong parts | "1.2" | Error: "Invalid version format" |
| Too many parts | "1.2.3.4" | Error: "Invalid version format" |
| Non-numeric | "1.2.x" | Error: "Invalid version format" |
| Negative | "-1.0.0" | Error: "Invalid version format" |

**Method**: Manual testing with malformed inputs using `./version_bump.sh <invalid-input>`

#### 1.3 File Operations
**Test**: Atomic writes prevent corruption

**Scenario**:
1. Start with valid version.txt
2. Run bump script
3. Verify temp file is used (`.tmp` extension)
4. Verify final file contains only new version
5. Verify no leftover temp files

**Method**: Manual inspection during script execution

---

### 2. Integration Tests

#### 2.1 Gradle Version Reading
**Test**: Gradle correctly reads version from version.txt

**Steps**:
```bash
# Set version
echo "1.2.3" > version.txt

# Check Gradle sees it
./gradlew :thorgServer:properties | grep "version: 1.2.3"
```

**Expected**: Output contains `version: 1.2.3`

#### 2.2 Gradle Build with Version
**Test**: JAR artifacts include correct version

**Steps**:
```bash
# Set version
echo "0.5.7" > version.txt

# Build
./gradlew :thorgServer:build

# Check artifact names
ls kotlin-jvm/thorgServer/build/libs/
```

**Expected**: Files include version in name (e.g., `thorgServer-0.5.7.jar`)

#### 2.3 End-to-End Workflow
**Test**: Bump -> Build -> Verify

**Steps**:
```bash
# 1. Start with known version
echo "0.0.1" > version.txt

# 2. Bump patch
./version_bump.sh patch
# Verify: version.txt contains "0.0.2"

# 3. Build
./gradlew :thorgServer:build

# 4. Verify artifact
ls build/libs/ | grep "0.0.2"
```

**Expected**: JAR contains version 0.0.2

---

### 3. Edge Case Tests

#### 3.1 Large Version Numbers
**Test**: Script handles large numbers correctly

| Bump Type | Input | Expected |
|-----------|-------|----------|
| patch | 0.0.999 | 0.0.1000 |
| minor | 0.999.0 | 0.1000.0 |
| major | 999.0.0 | 1000.0.0 |

**Rationale**: Ensure no overflow or string concatenation issues

#### 3.2 Multiple Rapid Bumps
**Test**: Script handles consecutive executions

**Steps**:
```bash
echo "0.0.1" > version.txt
./version_bump.sh patch
./version_bump.sh patch
./version_bump.sh patch
cat version.txt
```

**Expected**: `0.0.4`

#### 3.3 Concurrent Execution
**Test**: Script doesn't corrupt version.txt if run simultaneously

**Note**: This is a LOW priority test since version bumps should be done sequentially in practice.

**Steps**:
```bash
# Run two bumps in parallel (background jobs)
./version_bump.sh patch &
./version_bump.sh patch &
wait
cat version.txt
```

**Expected**: Valid semver format (though exact value may vary)

**Mitigation**: Atomic move operation (`mv`) is atomic on most filesystems

---

### 4. Error Recovery Tests

#### 4.1 Filesystem Full
**Test**: Script behavior when disk is full

**Note**: Hard to test in practice. Rely on atomic write strategy.

**Expected**: Either old version remains OR new version written completely (no partial writes)

#### 4.2 Permission Errors
**Test**: Clear error message when version.txt is read-only

**Steps**:
```bash
chmod 444 version.txt  # Read-only
./version_bump.sh patch
```

**Expected**: Error message about write permission

**Cleanup**:
```bash
chmod 644 version.txt
```

---

### 5. Regression Tests

#### 5.1 Gradle Configuration Phase
**Test**: Version read happens at configuration time (not build time)

**Steps**:
```bash
# Set version
echo "1.0.0" > version.txt

# Run Gradle without executing tasks (just configuration)
./gradlew :thorgServer:help

# Change version
echo "2.0.0" > version.txt

# Run again - should pick up new version
./gradlew :thorgServer:properties | grep "version:"
```

**Expected**: Second run shows `version: 2.0.0`

#### 5.2 No Regression in Build
**Test**: Existing build functionality still works

**Steps**:
```bash
# Clean build
./gradlew :thorgServer:clean
./gradlew :thorgServer:build

# Check for errors
echo $?  # Should be 0
```

**Expected**: Build succeeds without errors

---

## Test Execution Plan

### Pre-Implementation Testing
- None (creating new functionality)

### Post-Implementation Testing
1. **Manual Testing** (15 minutes)
   - Run version bump script with all three bump types (patch, minor, major)
   - Test various input values
   - Test error cases (invalid arguments, malformed versions)

2. **Gradle Integration** (5 minutes)
   - Verify Gradle picks up version
   - Build and check artifact names

3. **Edge Cases** (5 minutes)
   - Large numbers
   - Multiple rapid bumps
   - Invalid bump type argument

### Acceptance Criteria
- ✅ Version bump script works correctly for all three bump types
- ✅ All error cases handled gracefully (invalid args, malformed versions)
- ✅ Gradle integration works
- ✅ No regressions in build process
- ✅ Version format is valid semver
- ✅ Usage message is clear and helpful

---

## Test Environment
- **Location**: `/usr/local/workplace/mirror/thorg-root-mirror-4/source/libraries/kotlin-mp/kotlin-jvm/thorgServer`
- **Tools**: Bash, Gradle
- **Test Data**: version.txt with various inputs

---

## Test Documentation

### Test Log Format
For each test, record:
1. Test name
2. Input (version.txt content)
3. Command executed
4. Expected output
5. Actual output
6. Pass/Fail

### Example Test Log Entry
```
Test: Bump patch from 0.0.1
Input: version.txt contains "0.0.1"
Command: ./version_bump.sh patch
Expected: version.txt contains "0.0.2"
Actual: version.txt contains "0.0.2"
Status: PASS
```

---

## Debugging Tips

### If bump script fails:
1. Check version.txt exists: `ls -la version.txt`
2. Check version.txt format: `cat version.txt`
3. Check script permissions: `ls -la version_bump.sh`
4. Verify correct bump type argument: `./version_bump.sh` (shows usage)
5. Run with bash -x for debug: `bash -x ./version_bump.sh patch`

### If Gradle doesn't pick up version:
1. Check version.txt exists in thorgServer directory
2. Verify file content: `cat kotlin-jvm/thorgServer/version.txt`
3. Run Gradle with --info: `./gradlew :thorgServer:properties --info | grep version`
4. Check for configuration cache issues: `./gradlew --stop && ./gradlew :thorgServer:properties`

### If build artifacts have wrong version:
1. Verify project.version property: `./gradlew :thorgServer:properties | grep "^version:"`
2. Check for cached builds: `./gradlew :thorgServer:clean`
3. Rebuild: `./gradlew :thorgServer:build`
