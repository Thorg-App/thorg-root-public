---
desc: DO not skip individual tests. Tests must fail explicitly when dependency, setup or configuration is missing. NEVER write code that silently degrades or skips individual test functionality. Only entire test class is allowed to be enabled/disabled based on environment. NOT individual tests.
---


### Forbidden Patterns

**Environment detection that provides fallbacks:**
```kotlin
// BAD - masks missing Node.js environment
private val nodeProcess: dynamic = js("(typeof process !== 'undefined' ? process : {})")

// BAD - silently skips when dependency missing
if (isKotlinAvailable()) { runTests() }

// BAD - catches and ignores configuration errors
try { loadConfig() } catch (e: Exception) { useDefaults() }
```

**Conditional test skipping without explicit failure:**
```kotlin
// BAD - test appears to pass when it didn't run
@Test fun integTest() {
    if (!hasKotlin()) return  // silent skip
    // ...
}
```

### Required Patterns

**Fail immediately with clear error messages:**
```kotlin
// GOOD - explicit failure when environment wrong
private val nodeProcess: dynamic = js("process")  // throws if undefined

// GOOD - fail in test setup, not silently skip
@BeforeAll fun checkDependencies() {
    require(isKotlinOnPath()) { 
        "Integration tests require 'kotlin' on PATH. Current PATH: ${System.getenv("PATH")}" 
    }
}

// GOOD - explicit assertion for required config
@Test fun integTest() {
    val kotlinPath = System.getenv("KOTLIN_HOME") 
        ?: fail("KOTLIN_HOME environment variable must be set for integration tests")
    // ...
}
```

### Rationale

Silent fallbacks cause:
- Tests that "pass" in CI but test nothing
- Hours of debugging phantom issues
- False confidence in code that was never actually validated

When configuration is wrong, we want immediate, loud failure with actionable, clear error messages.