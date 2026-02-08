# Updated Implementation Plan: Structured Exception Cause Chain Serialization

## Feedback Response Summary

| Feedback Item | Decision | Rationale |
|---------------|----------|-----------|
| **DRY Violation** (stack trace includes class/message) | **ACCEPTED** | Stack trace should contain ONLY "\tat" prefixed frames. Class and message already exist in separate fields. |
| **Missing Cycle Detection** | **ACCEPTED** | Add MAX_CAUSE_DEPTH = 20 and track seen exceptions with identity set |
| **Test Strategy** (check message not stackTrace) | **ACCEPTED** | Update test to check `event.error.message` instead of `event.error.stackTrace` |
| **iOS Implementation Improvement** | **ACCEPTED** | Use `throwable.getStackTrace()` which returns `Array<String>` in Kotlin/Native |
| **Defensive Error Handling** | **ACCEPTED** | Add try-catch cascade like in existing `getStackTraceAsString` |
| **Simpler Alternative** (just causeMessage) | **REJECTED** | User explicitly wants recursive cause chain structure with ability to "recursively grab the values" from nested AsgardBaseException causes |

---

## Overview

This plan restructures `SerializableThrowable` to represent exception cause chains as nested objects rather than embedding the entire cause chain in a single stack trace string. Each exception in the chain becomes a separate structured object with its own stack trace (containing ONLY that exception's frames - no class/message duplication).

### Current vs Desired Structure

**Current JSON:**
```json
{
  "class": "SomeException",
  "stackTrace": "SomeException: message\n\tat class.method(file:line)\n\tat ...\nCaused by: CauseException: cause message\n\tat ...",
  "message": "message",
  "values": []
}
```

**Desired JSON:**
```json
{
  "class": "SomeException",
  "stackTrace": "\tat class.method(file:line)\n\tat class.otherMethod(file:line)",
  "message": "message",
  "values": [],
  "cause": {
    "class": "CauseException",
    "stackTrace": "\tat cause.method(file:line)\n\tat cause.other(file:line)",
    "message": "cause message",
    "values": [],
    "cause": null
  }
}
```

**Key:** The `stackTrace` field contains ONLY "\tat" prefixed frames. Class and message are NOT duplicated - they exist in their own fields.

---

## Implementation Approach

### Core Principles
- Keep `stackTrace` as a `String` (not structured array) for simplicity
- Stack trace contains ONLY stack frames (no class/message - avoids DRY violation)
- Add nullable `cause` field for recursive structure
- Add cycle detection with depth limit
- Create platform-specific function with defensive error handling

---

## Detailed Implementation Steps

### Step 1: Create Platform-Specific Stack Trace Formatter

Create a new `expect/actual` function to format only the current exception's stack trace elements (excluding cause chain AND excluding class/message).

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/util/Exceptions.kt`
```kotlin
/**
 * Formats only THIS exception's stack trace frames.
 * Returns ONLY stack frames, each on its own line, prefixed with "\tat ".
 * Does NOT include exception class name or message (those are in separate fields).
 * Does NOT include "Caused by:" sections.
 *
 * Example output:
 * ```
 * \tat com.example.MyClass.myMethod(MyClass.kt:42)
 * \tat com.example.Caller.call(Caller.kt:10)
 * ```
 */
expect fun formatStackTraceFramesOnly(throwable: Throwable): String
```

**File:** `asgardCore/src/jvmMain/kotlin/com/asgard/core/util/Exceptions.kt`
```kotlin
actual fun formatStackTraceFramesOnly(throwable: Throwable): String {
    return try {
        val stackTrace = throwable.stackTrace
        if (stackTrace.isEmpty()) {
            return ""
        }
        buildString {
            stackTrace.forEach { element ->
                append("\tat ")
                append(element.className)
                append(".")
                append(element.methodName)
                append("(")
                element.fileName?.let { append(it) }
                append(":")
                append(element.lineNumber)
                append(")")
                appendLine()
            }
        }.trimEnd()
    } catch (e: Exception) {
        try {
            "[Failed to format stack trace: ${e.message}]"
        } catch (e: Exception) {
            "[Failed to format stack trace]"
        }
    }
}
```

**File:** `asgardCore/src/iosMain/kotlin/com/asgard/core/util/Exceptions.kt`
```kotlin
actual fun formatStackTraceFramesOnly(throwable: Throwable): String {
    return try {
        // Kotlin/Native provides getStackTrace() returning Array<String>
        val frames = throwable.getStackTrace()
        if (frames.isEmpty()) {
            return ""
        }
        buildString {
            frames.forEach { frame ->
                append("\tat ")
                append(frame)
                appendLine()
            }
        }.trimEnd()
    } catch (e: Exception) {
        try {
            "[Failed to format stack trace: ${e.message}]"
        } catch (e: Exception) {
            "[Failed to format stack trace]"
        }
    }
}
```

### Step 2: Modify SerializableThrowable Data Class

**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/data/SerializableThrowable.kt`

Add the `cause` field to the data class:

```kotlin
@Serializable
data class SerializableThrowable(
    @SerialName("class") val className: String,
    val stackTrace: String,
    val message: String,
    val values: List<SerializableVal>,
    val cause: SerializableThrowable? = null  // NEW: Nullable cause for recursive structure
) : AsgardSerializable {
    // ... existing toJson() method unchanged
}
```

### Step 3: Modify fromThrowable with Cycle Detection

Update the `fromThrowable` companion method to:
1. Use the new `formatStackTraceFramesOnly` function
2. Recursively convert the cause chain
3. Detect cycles and enforce depth limit

```kotlin
companion object {
    private const val MAX_CAUSE_DEPTH = 20

    fun fromThrowable(throwable: Throwable): SerializableThrowable {
        return fromThrowableInternal(
            throwable = throwable,
            depth = 0,
            seenExceptions = mutableListOf()
        )
    }

    private fun fromThrowableInternal(
        throwable: Throwable,
        depth: Int,
        seenExceptions: MutableList<Throwable>
    ): SerializableThrowable {
        // Detect cycle using identity comparison or depth limit
        val causeTruncated = depth >= MAX_CAUSE_DEPTH || seenExceptions.any { it === throwable }

        if (!causeTruncated) {
            seenExceptions.add(throwable)
        }

        return if (throwable is AsgardBaseException) {
            asgardBaseException(throwable, depth, seenExceptions, causeTruncated)
        } else {
            fallback(throwable, depth, seenExceptions, causeTruncated)
        }
    }

    private fun asgardBaseException(
        throwable: AsgardBaseException,
        depth: Int,
        seenExceptions: MutableList<Throwable>,
        causeTruncated: Boolean
    ): SerializableThrowable {
        return SerializableThrowable(
            stackTrace = getStackTrace(throwable),
            className = throwable::class.qualifiedName!!,
            message = throwable.message ?: "",
            values = throwable.values.map { it.toSerializableVal() },
            cause = if (causeTruncated) {
                null  // Don't recurse - cycle or depth limit reached
            } else {
                throwable.cause?.let { fromThrowableInternal(it, depth + 1, seenExceptions) }
            }
        )
    }

    private fun fallback(
        throwable: Throwable,
        depth: Int,
        seenExceptions: MutableList<Throwable>,
        causeTruncated: Boolean
    ): SerializableThrowable {
        return SerializableThrowable(
            className = throwable::class.qualifiedName ?: throwable::class.simpleName ?: "Unknown",
            stackTrace = getStackTrace(throwable),
            message = throwable.message ?: "",
            values = listOf(),
            cause = if (causeTruncated) {
                null  // Don't recurse - cycle or depth limit reached
            } else {
                throwable.cause?.let { fromThrowableInternal(it, depth + 1, seenExceptions) }
            }
        )
    }

    private fun getStackTrace(throwable: Throwable): String {
        return if (throwable is AsgardBaseException && throwable.shouldOmitStackTraceFromLogging) {
            "[omitted]"
        } else {
            formatStackTraceFramesOnly(throwable)  // CHANGED: Use new function
        }
    }
}
```

### Step 4: Update Tests

**File:** `asgardCore/src/jvmTest/kotlin/com/asgard/core/data/SerializableThrowableTest.kt`

Add new test cases:

```kotlin
describe("fromThrowable with exception having cause") {
    val causeException = IllegalStateException("root cause")
    val outerException = RuntimeException("outer error", causeException)
    val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

    it("THEN outer exception is captured correctly") {
        serializableThrowable.className shouldBe "java.lang.RuntimeException"
        serializableThrowable.message shouldBe "outer error"
    }

    it("THEN cause is captured as nested object") {
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.className shouldBe "java.lang.IllegalStateException"
        serializableThrowable.cause!!.message shouldBe "root cause"
        serializableThrowable.cause!!.cause shouldBe null
    }

    it("THEN outer stackTrace does NOT contain 'Caused by'") {
        serializableThrowable.stackTrace shouldNotContain "Caused by"
    }

    it("THEN stackTrace contains ONLY frames (no class/message)") {
        serializableThrowable.stackTrace shouldNotContain "RuntimeException"
        serializableThrowable.stackTrace shouldNotContain "outer error"
        // Every non-empty line should start with "\tat "
        serializableThrowable.stackTrace.lines()
            .filter { it.isNotBlank() }
            .forEach { line ->
                line shouldStartWith "\tat "
            }
    }
}

describe("fromThrowable with cycle detection") {
    it("THEN handles circular cause reference without stack overflow") {
        // Create circular reference (rare but possible)
        val exception1 = RuntimeException("first")
        val exception2 = RuntimeException("second", exception1)
        // Use reflection to create cycle (unusual but possible in exotic code)
        val causeField = Throwable::class.java.getDeclaredField("cause")
        causeField.isAccessible = true
        causeField.set(exception1, exception2)

        // Should not throw StackOverflowError
        val result = SerializableThrowable.fromThrowable(exception1)
        result.className shouldBe "java.lang.RuntimeException"
        // Cause chain should be truncated at some point
    }

    it("THEN enforces MAX_CAUSE_DEPTH limit") {
        // Create deep cause chain
        var current: Throwable = RuntimeException("root")
        repeat(30) { i ->
            current = RuntimeException("level-$i", current)
        }

        val result = SerializableThrowable.fromThrowable(current)

        // Count depth
        var depth = 0
        var node: SerializableThrowable? = result
        while (node != null) {
            depth++
            node = node.cause
        }

        depth shouldBeLessThanOrEqual 21  // MAX_CAUSE_DEPTH + 1 for the root
    }
}

describe("fromThrowable with multiple nested causes") {
    val rootCause = IllegalArgumentException("root")
    val middleCause = IllegalStateException("middle", rootCause)
    val outerException = RuntimeException("outer", middleCause)
    val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

    it("THEN entire cause chain is captured") {
        serializableThrowable.className shouldBe "java.lang.RuntimeException"
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.className shouldBe "java.lang.IllegalStateException"
        serializableThrowable.cause!!.cause shouldNotBe null
        serializableThrowable.cause!!.cause!!.className shouldBe "java.lang.IllegalArgumentException"
        serializableThrowable.cause!!.cause!!.cause shouldBe null
    }
}

describe("fromThrowable with AsgardBaseException having cause") {
    val causeException = RuntimeException("cause")
    val asgardException = AsgardBaseException("asgard error", causeException, Val("testVal", ValType.STRING_USER_AGNOSTIC))
    val serializableThrowable = SerializableThrowable.fromThrowable(asgardException)

    it("THEN values are captured in outer exception") {
        serializableThrowable.values.size shouldBe 1
        serializableThrowable.values[0].type shouldBe ValType.STRING_USER_AGNOSTIC
    }

    it("THEN cause has empty values list") {
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.values shouldBe emptyList()
    }
}

describe("fromThrowable with mixed AsgardBaseException and regular exception chain") {
    val rootCause = RuntimeException("root")
    val asgardCause = AsgardBaseException("asgard cause", rootCause, Val("causeVal", ValType.STRING_USER_AGNOSTIC))
    val outerException = RuntimeException("outer", asgardCause)
    val serializableThrowable = SerializableThrowable.fromThrowable(outerException)

    it("THEN AsgardBaseException values are captured at correct level") {
        serializableThrowable.values shouldBe emptyList()
        serializableThrowable.cause shouldNotBe null
        serializableThrowable.cause!!.values.size shouldBe 1
        serializableThrowable.cause!!.cause shouldNotBe null
        serializableThrowable.cause!!.cause!!.values shouldBe emptyList()
    }
}

describe("fromThrowable with exception without cause") {
    val exception = RuntimeException("no cause")
    val serializableThrowable = SerializableThrowable.fromThrowable(exception)

    it("THEN cause is null") {
        serializableThrowable.cause shouldBe null
    }
}

describe("fromThrowable with empty stack trace") {
    it("THEN stackTrace is empty string") {
        val exception = RuntimeException("test")
        exception.stackTrace = arrayOf()  // Clear stack trace
        val result = SerializableThrowable.fromThrowable(exception)
        result.stackTrace shouldBe ""
    }
}
```

### Step 5: Update Dependent Tests

**File:** `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/thorg_kernel_impl/ThorgKernelImplNotParserThrowsIntegTest.kt`

**CRITICAL CHANGE:** The test currently checks:
```kotlin
event.error.stackTrace shouldContain "Parsing failed-1"
```

This will BREAK because "Parsing failed-1" is the exception MESSAGE, not a stack frame. Update to:
```kotlin
// OLD (will break):
// event.error.stackTrace shouldContain "Parsing failed-1"

// NEW (correct):
event.error.message shouldContain "Parsing failed-1"
event.error.stackTrace shouldNotBe ""
event.error.stackTrace shouldNotContain "Caused by"

// Also update the second assertion:
// OLD:
// initError!!.stackTrace shouldContain "Parsing failed-1"
// NEW:
initError!!.message shouldContain "Parsing failed-1"
```

---

## Testing Strategy

### Unit Tests (SerializableThrowableTest)
1. **Single exception (no cause)** - verify `cause` is null
2. **Exception with one cause** - verify nested structure
3. **Exception with multiple nested causes** - verify deep nesting
4. **Mixed AsgardBaseException and regular exceptions** - verify `values` are captured at correct levels
5. **Stack trace format** - verify no "Caused by:" and no class/message in stack trace
6. **Stack trace omission** - verify `[omitted]` still works
7. **Serialization round-trip** - verify JSON structure is correct
8. **Null message handling** - verify empty string for null messages
9. **Cycle detection** - verify no StackOverflowError with circular references
10. **Depth limit** - verify MAX_CAUSE_DEPTH is enforced
11. **Empty stack trace** - verify empty string returned

### Integration Tests
- Run existing integration tests to ensure no regressions
- Update `ThorgKernelImplNotParserThrowsIntegTest` to check `message` field

### Manual Verification
- Build and run thorg-server
- Trigger an exception and inspect the JSON output
- Verify the nested cause structure appears correctly

---

## Potential Risks and Mitigations

### Risk 1: Breaking Change for Log Analysis Tools
**Impact:** Tools parsing stack traces may expect the old format
**Mitigation:**
- Document the change
- The new format is more structured and easier to parse
- Individual stack traces are still in standard Java format (just "\tat" lines)

### Risk 2: iOS Implementation
**Impact:** iOS previously had TODO; now using getStackTrace()
**Mitigation:**
- Kotlin/Native provides `getStackTrace()` returning `Array<String>`
- Added defensive error handling
- If getStackTrace() fails, graceful fallback

### Risk 3: Deep Cause Chains Could Cause Large JSON
**Impact:** An exception with many nested causes could produce large output
**Mitigation:**
- Added MAX_CAUSE_DEPTH = 20 limit
- Cycle detection prevents infinite loops

### Risk 4: kotlinx.serialization Recursive Structure
**Impact:** Recursive data classes might have issues with serialization
**Mitigation:**
- kotlinx.serialization handles recursive structures correctly
- The `cause` field being nullable prevents infinite recursion
- Added explicit tests for serialization

---

## Files to Modify

| File | Change |
|------|--------|
| `asgardCore/src/commonMain/kotlin/com/asgard/core/util/Exceptions.kt` | Add `expect fun formatStackTraceFramesOnly(throwable: Throwable): String` |
| `asgardCore/src/jvmMain/kotlin/com/asgard/core/util/Exceptions.kt` | Add `actual fun formatStackTraceFramesOnly(...)` with defensive error handling |
| `asgardCore/src/iosMain/kotlin/com/asgard/core/util/Exceptions.kt` | Add `actual fun formatStackTraceFramesOnly(...)` using getStackTrace() |
| `asgardCore/src/commonMain/kotlin/com/asgard/core/data/SerializableThrowable.kt` | Add `cause` field, update `fromThrowable` with cycle detection |
| `asgardCore/src/jvmTest/kotlin/com/asgard/core/data/SerializableThrowableTest.kt` | Add tests for cause chain, cycle detection, depth limit |
| `thorgCore/src/jvmTest/.../ThorgKernelImplNotParserThrowsIntegTest.kt` | **CRITICAL:** Change `stackTrace shouldContain` to `message shouldContain` |

---

## Implementation Order

1. Add `formatStackTraceFramesOnly` expect/actual declarations (with defensive error handling)
2. Add `cause` field to `SerializableThrowable`
3. Add cycle detection infrastructure (identity set, depth tracking)
4. Update `fromThrowable` to populate `cause` recursively with cycle detection
5. Update `getStackTrace` to use `formatStackTraceFramesOnly`
6. Add new unit tests for cause chain scenarios
7. Add tests for cycle detection and depth limit
8. **Update ThorgKernelImplNotParserThrowsIntegTest** - change assertions from `stackTrace` to `message`
9. Run full test suite
10. Manual verification

---

## CONVERGENCE_READY

All blocking issues have been addressed:

1. **DRY Violation - FIXED**: Stack trace now contains ONLY "\tat" prefixed frames. No class/message duplication.

2. **Missing Cycle Detection - FIXED**: Added MAX_CAUSE_DEPTH = 20 and identity-based seen list to prevent infinite recursion.

3. **Test Strategy - FIXED**: ThorgKernelImplNotParserThrowsIntegTest will be updated to check `event.error.message` instead of `event.error.stackTrace`.

4. **iOS Implementation - IMPROVED**: Now uses Kotlin/Native's `throwable.getStackTrace()` which returns `Array<String>`.

5. **Defensive Error Handling - ADDED**: Both JVM and iOS implementations have try-catch cascades matching the existing `getStackTraceAsString` pattern.
