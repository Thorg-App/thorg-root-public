
<file name="0_project_overview.md">
## Project Overview

This Kotlin MultiPlatform project is part of Thorg, a Personal Knowledge Management (PKM) tool similar to Dendron & Obsidian.

### Purpose
- Local-first PKM with Markdown notes
- Cross-platform: JVM, JavaScript (Browser + Node.js)
- Lucene-based full-text search
</file name="0_project_overview.md">

<file name="1_structure.md">
### Library Architecture

- **`asgard*` modules**: General-purpose, lower-level libraries (asgardCore, asgardGit, asgardTestTools, etc.)
- **`thorg*` modules**: Application-specific code (thorgCore, thorgSandbox, etc.)
- Modules with JS target (in addition to JVM target) are split into two layers:
    - **`xxxShared` modules**: Libraries with additional Browser & NodeJS target support.
    - **`xxxNodeJS` modules**: Libraries with additional NodeJS support.
    - More info on JS see ${THORG_KOTLIN_MP_ROOT:?}/ai_input/memory/deep/5_js_target_support.md
- **Core constraint**: thorgCore must not include UI or server dependencies

### Module Structure

Each module follows this pattern:

```
moduleName/
├── moduleName.build.gradle.kts  # Named after module
├── src/
│   ├── commonMain/kotlin/       # Platform-independent code (best place for logic code)
│   ├── commonTest/kotlin/       # Platform-independent tests (primarily used in [xxxShared, xxxNodeJS] packages)
│   ├── jvmMain/kotlin/          # JVM-specific code
│   ├── jvmTest/kotlin/          # JVM-specific tests (for non [xxxShared, xxxNodeJS] put tests here).
│   ├── jsMain/kotlin/           # JavaScript-specific code (for JS-enabled modules)
│   └── jsTest/kotlin/           # JavaScript tests (avoid this use [commonTest] instead)
└── gradle.properties           # Module-specific properties
```
</file name="1_structure.md">

<file name="2_build.md">
### Build Commands

Build the entire project:

```bash
./gradlew buildLibs
```

Build specific module (for JVM only preferred for faster iteration)

```bash
./gradlew "thorgCore:compileKotlinJvm" "thorgCore:compileTestKotlinJvm"
```

Clean and compile:

```bash
./gradlew clean
./gradlew compile
```

</file name="2_build.md">

<file name="2_test.md">

### Testing

#### Turning on console out from tests (println to work)

```bash
export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
```

#### Output to tmp file from test (to keep debug output more focused than println)

```kt
val file = com.asgard.core.file.file("./.tmp/<name-tmp-file>")

file.appendText("text to append")
```

#### Finding log output of last failed test

When test fails all the output from `Out` that was accumulated will be dumped:

1) To unique file (see failed test output) AND 2) to cached location at
   `$PWD/.out/tmp/last_dumped_out_lines_from_test.jsonl`.

#### Running Tests

Run all unit tests:

```bash
# Output of tests is quite verbose so pipe it to a file instead of console
# 
# [eai2_capture_out] will redirect STDOUT/STDERR to files
eai2_capture_out ./gradlew jvmTest
```

Run a single test class:

```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="<fullClassName>"

# Example:
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.shallowParse.impl.NoteNameUtilTest"
```

Note: `singleJvmTestAuto` automatically finds which module contains the test class, so you don't need to specify
`<libName>:`.

### Integration Tests

Enable integration tests by setting environment variables:

```bash
export ASGARD_RUN_INTEG_TESTS=true
export ASGARD_RUN_LOAD_INTEG_TESTS=true
export ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS=true

./gradlew jvmTest
```


</file name="2_test.md">

<file name="3_kotlin_development_standards.md">
# Kotlin Development Standards

## Core Principles
You should already have the following in your context `${THORG_ROOT:?}/ai_input/memory/principles.md` make sure to follow them.

## Kotlin specific 
### 5. Always Favor Compile-Time Checking Over Runtime
- Push checks to compilation time instead of runtime
- Let the compiler catch errors early

**Avoid `else` branches in `when` expressions for sealed classes/enums:**

```kotlin
fun SomeElement.convert(): ThorgElement = when (this) {
    // ✅ DO: Handle all cases explicitly
    is X -> ThorgX
    is Y -> ThorgY
    // ❌ DON'T: Hide missing cases with else - prevents compile-time checking
    // else -> throw IllegalArgumentException("Unknown: $this")
}
```

## Thread-Safety is a MUST
- Use mutexes where necessary.
- Double check libraries to adhere with their thread safety.
- Use synchronized wrappers like MutableSynchronizedList 

## Exception Handling

### Structured Exceptions
- All exceptions MUST be descendants of `AsgardBaseException`
- User-caused exceptions should be descendants of `AsgardUserCausedException`

## Logging

### Use Structured Logging with Specific ValType

```kotlin
private val out = outFactory.getOutForClass(OrderProcessor::class)

suspend fun processOrder(orderId: String) {
    // ✅ DO: Use specific ValType
    out.info("processing_order", Val(orderId, ValType.ORDER_ID))
    
    // ❌ DON'T: Use println
    // println("Processing order: $orderId")
    
    // ❌ DON'T: Use incorrect ValType
    // out.info("processing_order", Val(orderId, ValType.STRING))
}
```

**Important:**
- ValType MUST be **specific** to the type of value being logged
- ✅ DO CREATE new ValType enumerations when there isn't a good fit already
- ❌ DON'T use incorrect ValType when using Val
- ❌ DON'T use println



## Kotlin Multiplatform Best Practices

### 1. Maximize Common Code
- Put as much code as possible in `commonMain`
- Minimize platform-specific implementations

### 2. Favor Kotlin MP Constructs Over Java
- Use Kotlin Multiplatform constructs instead of Java equivalents
- Example: `kotlinx.coroutines.sync.Mutex` instead of `synchronized`

### 3. Prefer Interfaces Over expect/actual Classes
- Use dependency injection with interfaces instead of expect/actual classes
- More flexible and testable approach

```kotlin
// ✅ DO: Interface-based approach
interface DateFormatter {
    fun format(timestamp: Long): String
}
expect fun createDateFormatter(): DateFormatter

// ❌ AVOID: expect/actual classes
expect class DateFormatter {
    fun format(timestamp: Long): String
}
```

### 4. Minimal Expectations
- Define only essential platform differences in `expect` declarations
- Keep platform-specific code to a minimum

## Refactoring Policy

### Clean Changes: Avoid `@Deprecated`
- Refactor directly rather than marking code as `@Deprecated`
- When deprecation is unavoidable:
    1. Execute as a multi-step process for safety
    2. Commit as you go

## Naming Conventions

### Gradle Build Files
Follow this pattern for easier searching in IntelliJ:
```
- rootDir/
  - rootDir.build.gradle.kts
  - settings.gradle.kts
  - subA/
    - subA.build.gradle.kts
  - subB/
    - subB.build.gradle.kts
```

**Reason:** Easier to search for build scripts in IntelliJ by package name

### JavaScript Target Naming
- `*Shared` modules: Browser + Node.js support
- `*NodeJs` modules: Node.js only support


</file name="3_kotlin_development_standards.md">

<file name="4_testingStandards.md">
## Testing Standards
### Common Testing Rules
- **Prefer focused tests with descriptive names** over broad tests with comments.
- OK to use unorthodox test class&function names like SomeClass__XXX__YYY when it aids clarity.



</file name="4_testingStandards.md">

<file name="4_testingStandards.noJsTarget.md">
Testing standards for packages targeting JVM only. No JS target. 

**NOT for "...Shared", NOT for **...NodeJS** packages.** 


### Test Structure

**Use Kotest DescribeSpec** with GIVEN/WHEN/THEN pattern.

- **Unit tests**: Extend `AsgardDescribeSpec`
- New tests should be placed within `jvmTest`.
- **Integration tests**: IF its ThorgKernel related integ test THEN Extend `ThorgKernelDescribeSpec` (provides `kernel`
  property of type `ThorgKernelForTests`, and does kernel initialization & cleanup)
    - ThorgKernelForTests has `TestNoteFactory`
        - `TestNoteFactory` is useful for test note creation.
    - Note if you modify/create notes then call `kernel.awaitZeroOutstandingEventsWithoutDelay()` to ensure all events are
      processed prior to assertions.
- `delay` MUST not be used for synchronization. Instead, use sync primitives like `CountDownLatch`, `CountingLatch`,
  `CompletableDeferred`.

### Integration Test Configuration

Always guard integration tests:

```kotlin
@OptIn(ExperimentalKotest::class)
class MyIntegrationTest : ThorgKernelDescribeSpec({
  describe("integration test").config(enabledIf = { isIntegTestEnabled() }) {
    // test logic
  }
})
```

</file name="4_testingStandards.noJsTarget.md">

<file name="6_version_management.md">
## Version Management

All library versions are managed through **Gradle Version Catalog** in `gradle/libs.versions.toml`.

More details on management in **[version_management.md](./doc/claude_md/version_management.md)**

### Highlighted: Critical Version Constraints

⚠️ **Do not upgrade these without review**:

- **KSP**: Must use 1.x (currently 2.1.20-1.0.32), NOT 2.x (incompatible with Micronaut allopen plugin)
- **Micronaut**: Plugin version (4.5.5) differs from runtime version (4.9.3) intentionally

See comments in `gradle/libs.versions.toml` for details.

### Key Dependencies

- **Gradle**: 8.12
- **Kotlin**: 2.1.20
- **JVM**: 17
- **Kotest**: 5.9.1
- **Lucene**: 9.12.3 (official Apache release)
- **Flexmark**: 0.64.8 (markdown parsing)

</file name="6_version_management.md">

<file name="9_generated_pointers_to_deep_memories.md">
<deep_memory_pointers>

| File | Description |
|------|-------------|
| ${THORG_KOTLIN_MP_ROOT}/ai_input/memory/deep/5_js_kotest_use_flat_structure.md | For Kotlin tests with **Javascript target** use StringSpec flat test structure. |
| ${THORG_KOTLIN_MP_ROOT}/ai_input/memory/deep/5_js_target_support.md | Guide on JavaScript target support in Kotlin Multiplatform libraries. |
| ${THORG_KOTLIN_MP_ROOT}/ai_input/memory/deep/testing_with_race_conditions_with_chaos_snail.md | When there is a need to test race conditions use ChaosSnail to control order |

</deep_memory_pointers>

</file name="9_generated_pointers_to_deep_memories.md">
