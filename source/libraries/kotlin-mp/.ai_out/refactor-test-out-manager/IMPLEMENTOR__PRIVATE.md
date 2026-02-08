# IMPLEMENTOR Private Context: refactor-test-out-manager

## Implementation Status: COMPLETE

All tasks from the implementation plan have been completed.

## Key Decisions Made

### 1. TestOutManagerImpl location
Placed in `impl` package alongside `TestOutManagerStaticWrapImpl`:
`asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImpl.kt`

### 2. CACHED_LAST_DUMPED_OUT_FILE duplication
Defined in `TestOutManagerImpl.companion` and referenced from `TestOutManagerStatic.companion`:
```kotlin
// In TestOutManagerStatic
val CACHED_LAST_DUMPED_OUT_FILE: File = TestOutManagerImpl.CACHED_LAST_DUMPED_OUT_FILE
```
This avoids breaking existing code that accesses via `TestOutManagerStatic.CACHED_LAST_DUMPED_OUT_FILE`.

### 3. testOutFactory type casting
In `TestOutManagerStatic`, `testOutFactory` is now a getter that casts:
```kotlin
val testOutFactory: AlmostDevNullOutFactory
  get() = instance.outFactory as AlmostDevNullOutFactory
```
This maintains the original type (`AlmostDevNullOutFactory`) for callers that depend on the specific type.

### 4. getInstance() change
Changed from:
```kotlin
fun getInstance(): TestOutManager = TestOutManager.standard()  // creates via wrapper
```
To:
```kotlin
fun getInstance(): TestOutManager = instance  // returns direct instance
```
This is more efficient and returns the actual `TestOutManagerImpl` instance.

## Test Design

The auto-fail test (`AsgardDescribeSpec__AutoFailOnError__Test`) uses a different approach than typical tests:
- Disables auto-verification: `afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DontAutoVerify`
- Manually calls `testOutManager.verifyNoLinesAtOrAbove()` and catches the exception
- This allows testing the verification mechanism itself without being affected by it

## Future Work (Out of Scope)

1. Remove `TestOutManagerStaticWrapImpl` - deferred per user requirements
2. Eventually deprecate static access via `TestOutManagerStatic` in favor of DI

## Commands for Testing

```bash
# Run all related tests
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.AsgardDescribeSpecInActionIntegTest"
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.testTools.AsgardDescribeSpec__AutoFailOnError__Test"
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.asgard.core.out.impl.for_tests.testout.impl.TestOutManagerImplTest"

# Compile only
./gradlew "asgardCore:compileKotlinJvm" "asgardCore:compileTestKotlinJvm" "asgardTestTools:compileKotlinJvm" "asgardTestTools:compileTestKotlinJvm"
```

## Relevant Files

- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/impl/TestOutManagerImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/for_tests/testout/TestOutManagerStatic.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpec__AutoFailOnError__Test.kt`
