# JavaScript Target Guide for Kotlin Multiplatform

This guide explains how to work with JavaScript targets in the Thorg kotlin-mp project.

## Overview

Some libraries in this project support JavaScript compilation in addition to JVM and iOS. These libraries enable sharing code between server-side (JVM), mobile (iOS), and JavaScript (browser or Node.js) environments.

## Plugin Types

### Overview

The project supports two types of JavaScript targets:

| Plugin | Use Case | Targets | TypeScript | Example |
|--------|----------|---------|------------|---------|
| `buildlogic.kotlin-multiplatform-with-shared-js` | Browser + Node.js | Node.js + Browser | ✅ | `asgardCoreShared` |
| `buildlogic.kotlin-multiplatform-with-node-js` | Node.js only | Node.js | ✅ | Future `*NodeJs` libs |

### When to Use Shared JS (Browser + Node.js)

Use `buildlogic.kotlin-multiplatform-with-shared-js` when:
- ✅ Code needs to run in browser environments (VSCode webview, web apps)
- ✅ You need webpack dev server for live development
- ✅ You're building UI components or browser-specific features
- ✅ Library will be consumed by browser-based TypeScript/JavaScript

**Naming Convention:** `*Shared` suffix (e.g., `asgardCoreShared`, `thorgCoreShared`)

**Currently JS-enabled**: `asgardCoreShared`, `thorgCoreShared`

### When to Use Node.js Only

Use `buildlogic.kotlin-multiplatform-with-node-js` when:
- ✅ Code only needs Node.js APIs (file system, process, etc.)
- ✅ You're building VSCode extension backend (runs in Node.js)
- ✅ You're building CLI tools or server utilities
- ✅ You don't need browser compatibility
- ✅ You want faster builds (no browser compilation/webpack)

**Naming Convention:** `*NodeJs` suffix (e.g., `asgardUtilsNodeJs`)

**Benefits over Shared JS:**
- Faster builds (no browser target compilation)
- Smaller output (no webpack bundling)
- Full access to Node.js APIs without browser compatibility concerns

## Requirements for JS-Enabled Libraries

1. **Naming**:
   - Shared JS: Use `*Shared` suffix
   - Node.js only: Use `*NodeJs` suffix
2. **Dependencies**: No JVM-only dependencies in `commonMain`
   - ❌ JGit (Java Git library)
   - ❌ Lucene (Java search library)
   - ✅ Kotlin stdlib, coroutines
   - ✅ Pure Kotlin libraries

3. **JVM-only dependencies allowed in**: `jvmMain`, `jvmTest` source sets only

## Source Set Structure

```
myLibraryShared/  (or myLibraryNodeJs/)
├── src/
│   ├── commonMain/kotlin/   # Shared across all targets
│   ├── commonTest/kotlin/   # Shared tests (rarely used)
│   ├── jvmMain/kotlin/      # JVM-specific code
│   ├── jvmTest/kotlin/      # JVM tests
│   ├── jsMain/kotlin/       # JavaScript-specific code
│   ├── jsTest/kotlin/       # JavaScript tests
│   ├── iosMain/kotlin/      # iOS-specific code
│   └── iosTest/kotlin/      # iOS tests
└── myLibraryShared.build.gradle.kts
```

**Note**: `jsMain` code differences:
- **Shared JS**: Can use browser DOM APIs or Node.js APIs
- **Node.js Only**: Should use Node.js-specific APIs (fs, process, etc.)

## Build Commands by Plugin Type

### Shared JS (Browser + Node.js)

```bash
# Compile
./gradlew myLibraryShared:compileKotlinJs
./gradlew myLibraryShared:compileTestKotlinJs

# Test (runs in BOTH Node.js with Mocha AND Browser with Karma/ChromeHeadless)
./gradlew myLibraryShared:jsTest        # Runs both jsNodeTest + jsBrowserTest
./gradlew myLibraryShared:jsNodeTest    # Node.js only
./gradlew myLibraryShared:jsBrowserTest # Browser only
# Test results: build/test-results/jsTest/

# Browser dev server with live reload
./gradlew myLibraryShared:jsBrowserDevelopmentRun
# Server at: http://localhost:8081

# Production browser bundle
./gradlew myLibraryShared:jsBrowserProductionWebpack
# Output: build/dist/js/productionExecutable/
```

### Node.js Only

```bash
# Compile
./gradlew myLibraryNodeJs:compileKotlinJs
./gradlew myLibraryNodeJs:compileTestKotlinJs

# Test (runs in Node.js with Mocha)
./gradlew myLibraryNodeJs:jsTest

# Production Node.js binary
./gradlew myLibraryNodeJs:compileProductionExecutableKotlinJs
# Output: build/compileSync/js/main/productionExecutable/kotlin/

# Run the compiled code
node build/compileSync/js/main/productionExecutable/kotlin/myLibraryNodeJs.js
```

## Why Not All Libraries?

Most libraries have JVM-only dependencies that cannot compile to JavaScript:

| Library | JVM-Only Dependency | Reason |
|---------|-------------------|--------|
| `asgardCore` | JGit | Java Git library |
| `thorgCore` | Lucene | Java search indexing |
| `asgardTestTools` | Kotest JVM | JVM testing framework |

These libraries remain JVM/iOS only.

## Adding JS Target to New Library - Decision Tree

### Step 0: Choose Plugin Type

Ask yourself:

1. **Will this code run in a browser?**
   - ✅ Yes → Use `buildlogic.kotlin-multiplatform-with-shared-js`
   - ❌ No → Continue to question 2

2. **Does this code need Node.js-specific APIs?**
   - ✅ Yes (file system, process, etc.) → Use `buildlogic.kotlin-multiplatform-with-node-js`
   - ❌ No → Use base `buildlogic.kotlin-multiplatform` (no JS)

3. **Do you need faster iteration and smaller builds?**
   - ✅ Yes, and browser not needed → Use `buildlogic.kotlin-multiplatform-with-node-js`

### For Shared JS (Browser) Libraries

**Step 1: Create Library with `*Shared` Suffix**

```bash
mkdir -p myLibraryShared/src/{commonMain,jsMain,jsTest}/kotlin
```

**Step 2: Use Shared JS Plugin**

```kotlin
// myLibraryShared.build.gradle.kts
plugins {
    id("buildlogic.kotlin-multiplatform-with-shared-js")
}
```

**Step 3: Add Source Sets**

```
myLibraryShared/src/
├── commonMain/kotlin/com/asgard/mylib/
│   └── SharedCode.kt      # Accessible from all targets
├── jsMain/kotlin/com/asgard/mylib/
│   └── BrowserCode.kt     # Browser DOM APIs or Node.js APIs
└── jsTest/kotlin/com/asgard/mylib/
    └── SharedCodeTest.kt  # Automated tests (run in both Node.js and Browser)
```

**Step 4: Verify**

```bash
./gradlew myLibraryShared:compileKotlinJs
./gradlew myLibraryShared:jsTest
```

### For Node.js Only Libraries

**Step 1: Create Library with `*NodeJs` Suffix**

```bash
mkdir -p myLibraryNodeJs/src/{commonMain,jsMain,jsTest}/kotlin
```

**Step 2: Use Node.js Plugin**

```kotlin
// myLibraryNodeJs.build.gradle.kts
plugins {
    id("buildlogic.kotlin-multiplatform-with-node-js")
}
```

**Step 3: Add Source Sets**

```
myLibraryNodeJs/src/
├── commonMain/kotlin/com/asgard/mylib/
│   └── SharedCode.kt      # Accessible from all targets
├── jsMain/kotlin/com/asgard/mylib/
│   └── NodeJsCode.kt      # Node.js-specific APIs (fs, process, etc.)
└── jsTest/kotlin/com/asgard/mylib/
    └── SharedCodeTest.kt  # Automated tests (run in Node.js)
```

**Step 4: Verify**

```bash
./gradlew myLibraryNodeJs:compileKotlinJs
./gradlew myLibraryNodeJs:jsTest
```

## Testing in JavaScript

### Shared JS: Dual Test Execution

Tests run in BOTH environments:
1. **Node.js** with Mocha test runner (10s timeout)
2. **Browser** with Karma/ChromeHeadless

Test results show environment info:
```
getValidationMessage_shouldWork[js, browser, ChromeHeadless137.0.0.0, Linux0.0.0]
getValidationMessage_shouldWork[js, node, Node.js20.0.0]
```

Test reports:
- Node.js: `build/reports/tests/jsNodeTest/index.html`
- Browser: `build/reports/tests/jsBrowserTest/index.html`
- Combined: `build/reports/tests/jsTest/index.html`

### Node.js Only: Single Test Execution

Tests run only in Node.js with Mocha test runner.

Test results show environment info:
```
myTest_shouldWork[js, node, Node.js20.0.0]
```

Test reports: `build/reports/tests/jsTest/index.html`

## Common Issues

### Issue: "Could not resolve dependency"

**Cause**: JVM-only dependency in `commonMain`

**Solution**: Move JVM-only dependencies to `jvmMain` or `jvmTest`

### Issue: Port 8081 already in use (Shared JS only)

**Solution**: Stop other services on port 8081, or configure different port in webpack config

### Issue: "Task not found: compileKotlinJs"

**Cause**: Library doesn't have JS target

**Solution**: Verify library uses one of the JS plugins:
- `buildlogic.kotlin-multiplatform-with-shared-js`
- `buildlogic.kotlin-multiplatform-with-node-js`

### Issue: Browser APIs not available (Node.js only plugin)

**Cause**: Attempting to use browser-specific APIs (DOM, window, etc.) with Node.js only plugin

**Solution**: Switch to `buildlogic.kotlin-multiplatform-with-shared-js` plugin, or use Node.js alternatives

## TypeScript Definitions

Both plugin types generate TypeScript definitions automatically:

**Location**: `build/js/packages/<projectName>/kotlin/<projectName>.d.ts`
- Where `<projectName>` is `ThorgKotlinMP-<moduleName>`
- Example: `ThorgKotlinMP-asgardCoreShared`

**Usage**:
- Only declarations marked with `@OmniExport` (or `@JsExport`) are included
- Use `@JsName` to control exported function names
- **Note**: `@OmniExport` is the preferred annotation that works in `commonMain`. It's a typealias to `@JsExport` on JS targets and a no-op on other platforms.

**Example**:
```kotlin
import asgardCoreShared.annotation.OmniExport

@OmniExport
@JsName("validateEmail")
fun isValidEmail(email: String): Boolean {
    return email.contains("@")
}
```

Generates TypeScript:
```typescript
export function validateEmail(email: string): boolean;
```

## Module-Specific Documentation

For detailed validation and troubleshooting for specific modules:
- **asgardCoreShared**: See `asgardCoreShared/doc/js-validation-guide.md`

## Plugin Comparison Reference

See `doc/claude_md/js-plugin-comparison.md` for detailed comparison matrix.

## References

- [Kotlin/JS Project Setup](https://kotlinlang.org/docs/js-project-setup.html)
- [Running Kotlin/JS](https://kotlinlang.org/docs/running-kotlin-js.html)
- Reference implementation: `/home/nickolaykondratyev/git_repos/glassthought-sandbox`
