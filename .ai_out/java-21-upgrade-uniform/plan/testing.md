# Testing Strategy

## Test Philosophy

Follow PARETO principle: Focus on high-value tests that catch real issues. No over-testing.

---

## Pre-Implementation Tests (Baseline)

### Purpose
Establish baseline to ensure we don't break anything that currently works.

### 1. Kotlin Multiplatform Tests
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp

# Run full test suite with Java 17 (current version)
export ASGARD_RUN_INTEG_TESTS=true
./gradlew jvmTest

# Capture results for comparison
./gradlew jvmTest 2>&1 | tee /tmp/java17-test-results.txt
```

### 2. VSCode Extension Tests
```bash
cd ${THORG_ROOT}/source/app/thorg-vscode

# Run core tests
npm run test:core

# Run all tests
npm run test
```

### 3. ThorgServer Build
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Build JAR
./build.sh

# Verify JAR created
ls -lh build/libs/thorgServer-*.jar
```

---

## Post-Implementation Tests (Validation)

### Phase 1: Gradle Build Files (After libs.versions.toml Change)

#### Test 1.1: Version Catalog Verification
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp

# Verify version picked up
./gradlew -q dependencies | grep -i "java"

# Check toolchain
./gradlew -q javaToolchains
```

**Expected Output**:
```
+ Version 21 detected
+ Vendor: Adoptium/Eclipse Temurin
+ Location: /path/to/temurin-21.jdk
```

#### Test 1.2: Clean Compilation
```bash
# Clean build directory
./gradlew clean

# Compile Kotlin JVM
./gradlew compileKotlinJvm compileTestKotlinJvm

# Build all libraries
./gradlew buildLibs
```

**Expected**: No compilation errors, all tasks SUCCESS.

#### Test 1.3: Unit Tests
```bash
# Run fast tests first (no integration tests)
./gradlew jvmTest

# Compare with baseline
diff /tmp/java17-test-results.txt <(./gradlew jvmTest 2>&1)
```

**Expected**: Same number of tests pass, no new failures.

#### Test 1.4: Bytecode Verification
```bash
# Check compiled class bytecode version
cd build/classes/kotlin/jvm/main
javap -v com/thorg/core/SomeClass.class | grep "major version"
```

**Expected**: `major version: 65` (Java 21)

---

### Phase 2: Jenkins Environment (After Shell Script Changes)

#### Test 2.1: Environment Variables
```bash
# Source Jenkins environment
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh

# Check all JAVA_HOME variables
env | grep JAVA.*HOME | sort

# Verify default
echo $JAVA_HOME
```

**Expected**:
```
JAVA_8_HOME=/Users/.../symlinks/JAVA_8_HOME
JAVA_11_HOME=/Users/.../symlinks/JAVA_11_HOME
JAVA_17_HOME=/Users/.../symlinks/JAVA_17_HOME
JAVA_21_HOME=/Users/.../symlinks/JAVA_21_HOME
JAVA_HOME=/Users/.../symlinks/JAVA_21_HOME  <-- Points to Java 21
```

#### Test 2.2: Java Version Check
```bash
# Verify correct Java in use
java -version

# Verify it's from JAVA_HOME
which java
ls -l $(which java)
```

**Expected**: Java 21.x from $JAVA_HOME/bin/java

#### Test 2.3: Environment Check Script
```bash
${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_check.sh
```

**Expected**: All checks pass, no errors.

#### Test 2.4: Symlink Creation
```bash
${THORG_ROOT}/source/tools/jenkins/setup/setup-symlink.sh

# Verify symlinks
ls -la ~/symlinks/ | grep JAVA
```

**Expected**: All Java symlinks created, JAVA_21_HOME exists.

---

### Phase 3: Full Integration Tests

#### Test 3.1: ThorgServer Build
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Clean build
./clean.sh
./build.sh

# Verify JAR
ls -lh build/libs/thorgServer-*.jar

# Check JAR manifest
unzip -p build/libs/thorgServer-*.jar META-INF/MANIFEST.MF | grep -i version
```

**Expected**: JAR built successfully, includes Java 21 bytecode.

#### Test 3.2: ThorgServer Startup Test
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp/kotlin-jvm/thorgServer

# Run server briefly to verify it starts
./_run_with_config_file.sh &
SERVER_PID=$!

# Wait for startup
sleep 10

# Check if running
ps -p $SERVER_PID

# Kill server
kill $SERVER_PID
```

**Expected**: Server starts without errors.

#### Test 3.3: VSCode Extension Integration
```bash
cd ${THORG_ROOT}/source/app/thorg-vscode

# Build server and copy
./build_server_and_copy.sh

# Compile extension
./compile.sh

# Run all tests
npm run test
```

**Expected**: All tests pass, server integrates correctly.

---

### Phase 4: Docker Environment

#### Test 4.1: Docker Build
```bash
cd ${THORG_ROOT}/submodules/claude-code-docker

# Rebuild Docker image
docker build -t thorg-dev:java21-test .devcontainer/
```

**Expected**: Build succeeds, no errors.

#### Test 4.2: Docker Java Verification
```bash
# Start container
docker run -it --rm thorg-dev:java21-test bash

# Inside container
java -version
echo $JAVA_HOME
which java

# Verify all Java versions
ls -la /usr/lib/jvm/ | grep temurin
```

**Expected**: Java 21 is default, all versions installed.

#### Test 4.3: Docker Build Test
```bash
# Inside Docker container
cd ${THORG_ROOT}/source/libraries/kotlin-mp

# Build
./gradlew clean buildLibs

# Run tests
./gradlew jvmTest
```

**Expected**: Builds and tests pass in Docker.

---

## Regression Test Suite

### Critical Paths to Test

#### 1. Lucene Integration
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp

# Run Lucene-related tests
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.lucene.LuceneSearchExecutorImplTest"
./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.lucene.NoteContentTextAnalyzerTest"
```

**Why**: Lucene is sensitive to Java version, verify it works with Java 21.

#### 2. Micronaut Integration
```bash
# Run Micronaut tests
./gradlew :thorgServer:test
```

**Why**: Micronaut uses reflection and annotation processing, verify compatibility.

#### 3. Kotlin Coroutines
```bash
# Run tests using coroutines heavily
export ASGARD_RUN_INTEG_TESTS=true
./gradlew :thorgCore:jvmTest
```

**Why**: Coroutines interact with JVM internals, verify behavior unchanged.

---

## Performance Baselines

### Build Time Comparison

```bash
# Java 17 baseline
time ./gradlew clean buildLibs > /tmp/java17-build-time.txt 2>&1

# After upgrade to Java 21
time ./gradlew clean buildLibs > /tmp/java21-build-time.txt 2>&1

# Compare
echo "Java 17 build time:"
grep "BUILD SUCCESSFUL" /tmp/java17-build-time.txt

echo "Java 21 build time:"
grep "BUILD SUCCESSFUL" /tmp/java21-build-time.txt
```

**Expected**: Similar or slightly faster build times with Java 21.

### Test Execution Time

```bash
# Measure test execution
time ./gradlew jvmTest --no-daemon > /tmp/test-time-java21.txt 2>&1

# Check results
grep "BUILD SUCCESSFUL" /tmp/test-time-java21.txt
```

**Expected**: No significant regression in test execution time.

---

## Test Automation

### CI/CD Pipeline Test

```bash
# Simulate Jenkins build
cd ${THORG_ROOT}

# Source Jenkins environment
source source/tools/jenkins/pipeline/_jenkins_env_source.sh

# Run sanity check
source/tools/jenkins/pipeline/jenkins_execute_sanity_check.sh

# Run full build
source/tools/jenkins/pipeline/jenkins_execute_build_kotlin.sh
```

**Expected**: Jenkins pipeline completes successfully.

---

## Edge Case Tests

### 1. Mixed Java Versions (Backward Compatibility)
```bash
# Switch to Java 17
source ${THORG_ROOT}/shell/env/modules/java.sh
java.set_version 17

# Try to build (should work but with toolchain mismatch warning)
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean buildLibs

# Switch back to Java 21
java.set_version 21
```

**Expected**: Gradle should still use Java 21 toolchain even if PATH has Java 17.

### 2. Fresh Clone Test
```bash
# Simulate new developer
git clone <repo> /tmp/thorg-fresh
cd /tmp/thorg-fresh

# Set Java 21
export JAVA_21_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export JAVA_HOME=$JAVA_21_HOME

# Build without environment scripts
cd source/libraries/kotlin-mp
./gradlew buildLibs
```

**Expected**: Build succeeds with just JAVA_HOME set.

### 3. Gradle Daemon Test
```bash
# Stop all Gradle daemons
./gradlew --stop

# Build (will start new daemon with Java 21)
./gradlew buildLibs

# Verify daemon uses Java 21
./gradlew --status
```

**Expected**: Daemon running with Java 21.

---

## Test Failure Handling

### If Tests Fail After Java 21 Upgrade

#### Step 1: Isolate the Failure
```bash
# Run single failing test
./gradlew singleJvmTestAuto -PtestClass="<FailingTestClass>" --info
```

#### Step 2: Check Java Version
```bash
# Verify Java version used for test
./gradlew jvmTest --info | grep -i "java version"
```

#### Step 3: Compare with Java 17
```bash
# Temporarily switch to Java 17
export JAVA_HOME=$JAVA_17_HOME
./gradlew clean singleJvmTestAuto -PtestClass="<FailingTestClass>"
```

#### Step 4: Investigate Root Cause
- JVM internal behavior change?
- Library incompatibility?
- Test timing issue?
- Reflection/annotation processing issue?

---

## Test Checklist

### Before Merging

- [ ] All unit tests pass (`./gradlew jvmTest`)
- [ ] Integration tests pass (with `ASGARD_RUN_INTEG_TESTS=true`)
- [ ] ThorgServer builds successfully
- [ ] ThorgServer starts without errors
- [ ] VSCode extension compiles
- [ ] VSCode extension tests pass
- [ ] Jenkins pipeline completes successfully
- [ ] Docker container builds and runs
- [ ] Build time not significantly slower
- [ ] No new warnings in build output
- [ ] Bytecode version is 65 (Java 21)
- [ ] Documentation updated

---

## Minimal Test Suite (If Time Constrained)

If full test suite is too time-consuming, run this minimal set:

```bash
# 1. Quick build check
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean compileKotlinJvm compileTestKotlinJvm

# 2. Fast tests only (skip integration tests)
./gradlew jvmTest -x integTest

# 3. ThorgServer build
cd kotlin-jvm/thorgServer
./build.sh

# 4. VSCode compile check
cd ${THORG_ROOT}/source/app/thorg-vscode
./compile.sh

# 5. Environment check
source ${THORG_ROOT}/source/tools/jenkins/pipeline/_jenkins_env_source.sh
java -version
```

**Time estimate**: 10-15 minutes (vs 45-60 minutes for full suite)

---

## Test Results Documentation

### Create Test Report

```bash
# After running tests
cat > /tmp/java21-test-report.md << 'EOF'
# Java 21 Upgrade Test Results

## Environment
- OS: macOS/Linux
- Java Version: $(java -version 2>&1 | head -n 1)
- Gradle Version: $(./gradlew --version | grep Gradle)
- Date: $(date)

## Test Results
- Unit Tests: PASS/FAIL
- Integration Tests: PASS/FAIL
- Build Time: X minutes
- Docker Build: PASS/FAIL
- Jenkins Pipeline: PASS/FAIL

## Notes
- (Any observations or issues)
EOF
```

---

## Continuous Testing

### Post-Merge Monitoring

1. Jenkins builds should all pass with Java 21
2. Monitor for any Java version related issues
3. Track build time changes over next few builds
4. Gather developer feedback on Java 21 experience

### Rollback Criteria

If any of these occur, consider rollback:
- More than 3 tests fail that passed with Java 17
- Build time increases by >20%
- Critical functionality broken (server won't start, etc.)
- Widespread developer environment issues

**Rollback is easy**: Single git revert of the upgrade commit.
