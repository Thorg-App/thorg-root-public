# Build Files - Gradle Configuration Changes

## Files to Modify

### 1. Version Catalog (Single Source of Truth)
**File**: `source/libraries/kotlin-mp/gradle/libs.versions.toml`

**Current** (line 17):
```toml
jvm = "17"
```

**Change to**:
```toml
jvm = "21"
```

**Impact**: This single change propagates to all modules via the version catalog.

**Related Comment** (line 143):
```toml
# Note: Using Lucene 9.x (not 10.x) for Java 17 compatibility (Lucene 10+ requires Java 21)
```

**Update comment to**:
```toml
# Note: Using Lucene 9.x. Lucene 10.x upgrade available when ready (requires Java 21+)
```

---

### 2. ThorgServer Build File
**File**: `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts`

**Lines to change**:

Line 87:
```kotlin
// BEFORE
sourceCompatibility = JavaVersion.toVersion("17")

// AFTER
sourceCompatibility = JavaVersion.toVersion("21")
```

Line 155:
```kotlin
// BEFORE
languageVersion.set(JavaLanguageVersion.of(17))

// AFTER
languageVersion.set(JavaLanguageVersion.of(21))
```

**Note**: These are HARDCODED strings and will NOT auto-update from version catalog. MUST be changed explicitly.

---

### 3. Compose App Build Logic
**File**: `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.compose-app.gradle.kts`

**Lines 91-92**:
```kotlin
// BEFORE
sourceCompatibility = JavaVersion.VERSION_17
targetCompatibility = JavaVersion.VERSION_17

// AFTER
sourceCompatibility = JavaVersion.VERSION_21
targetCompatibility = JavaVersion.VERSION_21
```

---

### 4. Multiplatform Build Logic
**File**: `source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.kotlin-multiplatform.gradle.kts`

**Line 48** (already uses version catalog):
```kotlin
jvmToolchain(libs.findVersion("jvm").get().toString().toInt())
```

**Action**: No change needed (automatically picks up version catalog change).

---

### 5. JVM-Only Modules
**Files**:
- `source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build.gradle.kts`
- `source/libraries/kotlin-mp/kotlin-jvm/thorgOECli/build.gradle.kts`
- `source/libraries/kotlin-mp/kotlin-jvm/asgardCoreJVM/build.gradle.kts`
- `source/libraries/kotlin-mp/kotlin-jvm/.template/template-for-jvm-lib/build.gradle.kts`

**Pattern** (example from thorgDevCli, lines 52-55):
```kotlin
java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(libs.versions.jvm.get().toInt()))
  }
}
```

**Action**: No change needed (automatically picks up version catalog change).

---

## Verification Strategy

### 1. Search for Hardcoded Java 17 References
```bash
rg -i "java.*17|jdk.*17|version.*17" --glob "*.gradle.kts" ${THORG_ROOT}/source/libraries/kotlin-mp
```

### 2. Verify Version Catalog Propagation
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew dependencies | grep -i "java\|jdk"
```

### 3. Test Compilation
```bash
cd ${THORG_ROOT}/source/libraries/kotlin-mp
./gradlew clean
./gradlew compileKotlinJvm
./gradlew compileTestKotlinJvm
```

### 4. Verify Toolchain
```bash
./gradlew -q javaToolchains
```

Expected output should show Java 21 being used.

---

## Compatibility Notes

### Gradle 8.12
- ✅ Supports Java 21 (tested up to Java 23)
- No changes needed to Gradle version

### Kotlin 2.1.20
- ✅ Supports Java 21 compilation
- ✅ Can target Java 21 bytecode
- No changes needed to Kotlin version

### Micronaut 4.9.3
- ✅ Supports Java 21
- Runtime version already at 4.9.3
- No changes needed

### KSP 2.1.20-1.0.32
- ✅ Works with Java 21
- Already on compatible version
- No changes needed

### Lucene 9.12.3
- ✅ Supports Java 11+
- Compatible with Java 21
- Future: Can upgrade to Lucene 10.x for Java 21 optimizations

---

## Build Script Changes Summary

| File | Lines Changed | Complexity |
|------|--------------|------------|
| libs.versions.toml | 1 line + 1 comment | LOW |
| thorgServer/build.gradle.kts | 2 lines | LOW |
| buildlogic.compose-app.gradle.kts | 2 lines | LOW |
| All others | 0 (auto-updated) | NONE |

**Total**: ~6 line changes across 3 files

---

## Testing Plan

### Minimal Test Suite
```bash
# 1. Clean build
./gradlew clean buildLibs

# 2. Run unit tests
./gradlew jvmTest

# 3. Build thorg-server JAR
cd kotlin-jvm/thorgServer
./build.sh
```

### Full Test Suite (if needed)
```bash
# Enable all integration tests
export ASGARD_RUN_INTEG_TESTS=true
export ASGARD_RUN_LOAD_INTEG_TESTS=true

# Run full test suite
./gradlew jvmTest
```

---

## Rollback Plan

If issues arise:
```bash
git checkout -- source/libraries/kotlin-mp/gradle/libs.versions.toml
git checkout -- source/libraries/kotlin-mp/kotlin-jvm/thorgServer/build.gradle.kts
git checkout -- source/libraries/kotlin-mp/build-logic/src/main/kotlin/buildlogic.compose-app.gradle.kts
./gradlew clean
```

Single commit means single revert if needed.

---

## Post-Change Validation

### 1. Verify Java Version in Use
```bash
./gradlew -q javaToolchains | grep -A5 "vendor"
```

### 2. Check Compiled Bytecode Version
```bash
javap -v build/classes/kotlin/jvm/main/SomeClass.class | grep "major version"
```

Should show `major version: 65` (Java 21)

### 3. Confirm No Java 17 References
```bash
rg "JavaVersion\.(VERSION_17|toVersion\(\"17\"\))" --glob "*.kts"
```

Should return no results (except in comments/docs).

---

## Future Considerations

### Lucene 10.x Upgrade
Once Java 21 is stable, consider upgrading Lucene:
- Current: 9.12.3 (Java 11+)
- Target: 10.3.1+ (Java 21+)
- Benefits: Performance improvements, new features
- Risk: API changes (already documented in existing plan)

### Gradle Wrapper Update
Consider updating Gradle wrapper if needed:
- Current: 8.12 (likely)
- Java 21 support: ✅
- Action: Monitor for Gradle updates
