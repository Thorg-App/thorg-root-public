# Implementation Plan: Stop SSE Event at Source (REVISED)

## Problem Understanding

### Goal
Prevent `MarkdownContentChangedEvent` from being emitted when the change originates from `WebviewEditor` - stopping the event at its **source** rather than filtering it later at the SSE translator level.

### User Feedback Addressed
1. **No YAML config** - Configuration should be explicit in code, not hidden in YAML files requiring tribal knowledge
2. **Stop at source** - Don't emit the event at all, rather than emitting and filtering later
3. **Use ThorgTestContext** - Test configuration should flow through the existing `ThorgTestContext.configOverrides` pattern

### Key Constraints
- Default behavior: Do NOT emit events from WebviewEditor -> NativeEditor (VSCode file-watching handles this)
- Tests that need these events should explicitly enable them via code configuration
- Follow manual DI pattern (constructor injection, no singletons)

## High-Level Architecture

### Current Flow (to be changed)
```
ThorgMarkdownEditorModelImpl
  -> emits MarkdownContentChangedEvent (unconditionally)
    -> EventSystem
      -> SseInternalEventBridge
        -> MarkdownContentChangedSseTranslator (conditionally returns emptySet)
          -> SSE streams
```

### New Flow
```
ThorgMarkdownEditorModelImpl
  -> checks MarkdownEditorConfig
  -> conditionally emits MarkdownContentChangedEvent
    -> EventSystem
      -> SseInternalEventBridge
        -> MarkdownContentChangedSseTranslator (always routes based on origin)
          -> SSE streams
```

### Key Design Decision
The config lives in `thorgCore` (where `ThorgMarkdownEditorModelImpl` resides), not in `thorgServer`. This allows:
- Kernel-level control over event emission
- Test configuration via `ThorgTestContext.configOverrides`
- Production configuration via `ThorgKernelBuilder` constructor

## Implementation Phases

### Phase 1: Create Config Class in thorgCore

**Goal:** Create a simple config data class for markdown editor behavior.

**Components Affected:** `thorgCore` module

**File to create:**
`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/config/MarkdownEditorConfig.kt`

**Key Steps:**
1. Create new file with data class
2. Define `emitEventsFromWebviewToNative: Boolean = false`
3. Add anchor point for traceability

**Interface Contract:**
```kotlin
package com.thorg.core.kernel.config

import com.asgard.core.annotation.AnchorPoint

/**
 * Configuration for markdown editor behavior.
 */
data class MarkdownEditorConfig(
    /**
     * Whether to emit MarkdownContentChangedEvent when webview editor changes content.
     *
     * When false (default), changes from WebviewEditor do NOT trigger event emission -
     * VSCode's file-watching handles native editor refresh automatically.
     *
     * When true, events are emitted for all origins (used in tests that verify SSE path).
     *
     * @AnchorPoint("anchor_point.markdown_editor_config")
     */
    @AnchorPoint("anchor_point.markdown_editor_config")
    val emitEventsFromWebviewToNative: Boolean = false,
)
```

**Verification:** File compiles, config class is accessible from thorgCore

---

### Phase 2: Modify ThorgMarkdownEditorModelImpl

**Goal:** Inject config and conditionally skip event emission for WebviewEditor origin.

**File to modify:**
`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`

**Key Steps:**
1. Add `config: MarkdownEditorConfig` to constructor parameters (after outFactory)
2. Add private helper method `shouldEmitEvent(origin: MarkdownChangeOrigin): Boolean`
3. Wrap the `eventEmitter.enqueueEventForEmission()` call in conditional check (lines ~105-112)
4. Add debug logging when event is skipped

**Key Change:**
```kotlin
// Add to constructor:
config: MarkdownEditorConfig = MarkdownEditorConfig(),

// Replace lines 105-112 with:
if (shouldEmitEvent(receivedFrom)) {
    eventEmitter.enqueueEventForEmission(
        MarkdownContentChangedEvent(
            filePath = change.filePath,
            markdown = change.markdown,
            frontmatterJson = change.frontmatterJson,
            origin = receivedFrom,
        )
    )
} else {
    out.debug("Skipping event emission for WebviewEditor (config disabled)") {
        listOf(Val(change.filePath, ValType.FILE_PATH_STRING))
    }
}

// Add helper method:
private fun shouldEmitEvent(origin: MarkdownChangeOrigin): Boolean {
    return when (origin) {
        MarkdownChangeOrigin.NativeEditor -> true  // Always emit for native -> webview
        MarkdownChangeOrigin.WebviewEditor -> config.emitEventsFromWebviewToNative
    }
}
```

**Dependencies:** Phase 1 must be completed first

**Verification:** Unit tests pass with both config values

---

### Phase 3: Update ThorgKernelBuilder

**Goal:** Accept and use the new config when building the kernel.

**File to modify:**
`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt`

**Key Steps:**
1. Add constructor parameter: `private val markdownEditorConfig: MarkdownEditorConfig = MarkdownEditorConfig()`
2. Pass config to `ThorgMarkdownEditorModelImpl` instantiation (around line 467)

**Change at constructor (after line 143):**
```kotlin
private val markdownEditorConfig: MarkdownEditorConfig = MarkdownEditorConfig(),
```

**Change at instantiation (around line 467):**
```kotlin
val thorgMarkdownEditorModel = ThorgMarkdownEditorModelImpl(
    echoCache = markdownEchoCache,
    vaultRegistry = vaultRegistry,
    eventEmitter = eventSystem,
    manualFileChangesEventEmitter = manualFileChangesEventEmitter,
    outFactory = outFactory,
    config = markdownEditorConfig,  // ADD THIS
)
```

**Dependencies:** Phase 2 must be completed first

**Verification:** Kernel builds successfully with explicit config

---

### Phase 4: Update Test Infrastructure

**Goal:** Wire config through ThorgTestContext and test setup.

**Files to modify:**
1. `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/kernelForTest/ThorgKernelForTestsFactory.kt`
2. `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/ThorgKernelTestSetup.kt`

**Key Steps:**

1. In `ThorgKernelForTestsFactory.kt`, add to `ConfigOverrides`:
```kotlin
data class ConfigOverrides(
    val visitationHistoryConfig: VisitationHistoryConfig = ...,
    val markdownEditorConfig: MarkdownEditorConfig = MarkdownEditorConfig(),  // ADD
)
```

2. In `ThorgKernelTestSetup.kt`, pass config to builder (around line 198):
```kotlin
val factory = ThorgKernelBuilder(
    // ... existing params ...
    markdownEditorConfig = thorgTestContext.configOverrides.markdownEditorConfig,  // ADD
)
```

**Verification:** Tests can override config via `ThorgTestContext(configOverrides = ConfigOverrides(markdownEditorConfig = MarkdownEditorConfig(emitEventsFromWebviewToNative = true)))`

---

### Phase 5: Update Production Wiring (Micronaut Server)

**Goal:** Production server uses default config (events disabled).

**File to modify:**
`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`

**Key Steps:**
1. Add `markdownEditorConfig = MarkdownEditorConfig()` to `ThorgKernelBuilder` call (around line 86)
   - Uses default=false, which is correct for production

**Verification:** Server starts with default config

---

### Phase 6: Remove Old Implementation

**Goal:** Clean up YAML-based config and SSE translator logic.

**Files affected:**
- DELETE: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SseConfig.kt`
- DELETE: `kotlin-jvm/thorgServer/src/test/resources/application-test.yml`
- MODIFY: `kotlin-jvm/thorgServer/src/main/resources/application.yml` (remove lines 1-7)
- MODIFY: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt`

**Key Steps:**

1. Delete `SseConfig.kt` entirely

2. Delete `application-test.yml` entirely

3. Remove from `application.yml` (lines 1-7):
```yaml
# SSE Configuration    <-- DELETE
# @AnchorPoint(...)    <-- DELETE
thorg:                 <-- DELETE
  sse:                 <-- DELETE
    ...                <-- DELETE
```

4. Simplify `MarkdownContentChangedSseTranslator.kt`:
```kotlin
// BEFORE:
@Singleton
class MarkdownContentChangedSseTranslator(
    private val sseConfig: SseConfig,  // REMOVE
) : SseEventTranslator<MarkdownContentChangedEvent> {

    override fun targetStreamsFor(event: MarkdownContentChangedEvent): Set<SseStreamId> {
        return when (event.origin) {
            MarkdownChangeOrigin.NativeEditor -> setOf(SseStreamId.ThorgMainWebview)
            MarkdownChangeOrigin.WebviewEditor -> {
                if (sseConfig.sendMarkdownChangesToNativeEditor) {  // REMOVE conditional
                    setOf(SseStreamId.ThorgExtHost)
                } else {
                    emptySet()
                }
            }
        }
    }
}

// AFTER:
@Singleton
class MarkdownContentChangedSseTranslator : SseEventTranslator<MarkdownContentChangedEvent> {

    override fun targetStreamsFor(event: MarkdownContentChangedEvent): Set<SseStreamId> {
        return when (event.origin) {
            MarkdownChangeOrigin.NativeEditor -> setOf(SseStreamId.ThorgMainWebview)
            MarkdownChangeOrigin.WebviewEditor -> setOf(SseStreamId.ThorgExtHost)
        }
    }
}
```

**Dependencies:** All previous phases must be completed

**Verification:** Code compiles, no references to deleted files

---

### Phase 7: Update Tests

**Goal:** Fix any broken tests and add coverage for new behavior.

**Files to modify:**

#### 7a. ThorgMarkdownEditorModelImplTest.kt
`thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`

**Key Steps:**
1. Add `config` parameter to all `ThorgMarkdownEditorModelImpl(...)` constructor calls
2. Add new test block for config behavior

**New tests to add:**
```kotlin
describe("GIVEN config.emitEventsFromWebviewToNative is false (default)") {
    describe("AND change is from WebviewEditor origin") {
        it("THEN does NOT emit MarkdownContentChangedEvent") {
            // Setup model with config = MarkdownEditorConfig(emitEventsFromWebviewToNative = false)
            // Call handleChange with WebviewEditor origin
            // Verify: eventEmitter.enqueueEventForEmission was NOT called
        }
    }

    describe("AND change is from NativeEditor origin") {
        it("THEN DOES emit MarkdownContentChangedEvent") {
            // Setup model with config = MarkdownEditorConfig(emitEventsFromWebviewToNative = false)
            // Call handleChange with NativeEditor origin
            // Verify: eventEmitter.enqueueEventForEmission WAS called
        }
    }
}

describe("GIVEN config.emitEventsFromWebviewToNative is true") {
    describe("AND change is from WebviewEditor origin") {
        it("THEN DOES emit MarkdownContentChangedEvent") {
            // Setup model with config = MarkdownEditorConfig(emitEventsFromWebviewToNative = true)
            // Call handleChange with WebviewEditor origin
            // Verify: eventEmitter.enqueueEventForEmission WAS called
        }
    }
}
```

#### 7b. MarkdownContentChangedSseTranslatorTest.kt
`kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslatorTest.kt`

**Key Steps:**
1. Remove all `SseConfig` references
2. Simplify tests - just verify origin-based routing

**Simplified test structure:**
```kotlin
describe("targetStreamsFor") {
    val translator = MarkdownContentChangedSseTranslator()

    describe("GIVEN event with NativeEditor origin") {
        it("THEN routes to ThorgMainWebview stream") {
            // ...
        }
    }

    describe("GIVEN event with WebviewEditor origin") {
        it("THEN routes to ThorgExtHost stream") {
            // Note: Event only reaches here if emission was enabled at source
            // ...
        }
    }
}
```

#### 7c. MarkdownEditorChangeControllerIntegTest.kt
`kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt`

**Key Steps:**
The test block at lines 124-155 ("GIVEN a subscriber to ThorgExtHost stream") tests WebviewEditor -> ThorgExtHost path.

**Options:**
1. **Remove test:** This path is now disabled by default in production
2. **Add comment:** Explain why this test no longer applies with current config
3. **Enable via ThorgTestContext:** Would require significant plumbing through Micronaut

**Recommendation:** Remove or skip the test block with explanatory comment:
```kotlin
// NOTE: WebviewEditor -> ThorgExtHost SSE path is disabled by default.
// Event emission is controlled at ThorgMarkdownEditorModelImpl level.
// To test this path, would need custom kernel config through Micronaut context.
// The core event emission logic is tested in ThorgMarkdownEditorModelImplTest.
```

**Verification:** All tests pass

---

## Technical Considerations

### Thread Safety
- `MarkdownEditorConfig` is immutable data class - thread-safe by design
- No shared mutable state introduced

### Error Handling
- No new error conditions introduced
- Event emission failure handling unchanged

### Performance
- Trivial: one boolean check before event emission
- Slightly more efficient: avoids event emission, serialization, and filtering when disabled

## Testing Strategy

### Unit Tests
1. `ThorgMarkdownEditorModelImplTest`:
   - GIVEN config.emitEventsFromWebviewToNative=false AND origin=WebviewEditor THEN no event emitted
   - GIVEN config.emitEventsFromWebviewToNative=true AND origin=WebviewEditor THEN event emitted
   - GIVEN origin=NativeEditor (any config) THEN event emitted

2. `MarkdownContentChangedSseTranslatorTest`:
   - GIVEN NativeEditor origin THEN routes to ThorgMainWebview
   - GIVEN WebviewEditor origin THEN routes to ThorgExtHost

### Integration Tests
- Core kernel integration tests should work with default config (events disabled)
- Server integration tests for SSE WebviewEditor path - remove or skip

### Edge Cases
- Config null/missing (not possible - data class has default)
- Rapid config changes (not applicable - config is set at construction time)

## Files Changed Summary

| Action | File Path |
|--------|-----------|
| CREATE | `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/config/MarkdownEditorConfig.kt` |
| MODIFY | `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt` |
| MODIFY | `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/ThorgKernelBuilder.kt` |
| MODIFY | `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/kernelForTest/ThorgKernelForTestsFactory.kt` |
| MODIFY | `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/ThorgKernelTestSetup.kt` |
| MODIFY | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt` |
| MODIFY | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt` |
| MODIFY | `kotlin-jvm/thorgServer/src/main/resources/application.yml` |
| DELETE | `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SseConfig.kt` |
| DELETE | `kotlin-jvm/thorgServer/src/test/resources/application-test.yml` |
| MODIFY | `thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt` |
| MODIFY | `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslatorTest.kt` |
| MODIFY | `kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeControllerIntegTest.kt` |

## Open Questions / Decisions Needed

1. **Integration test for WebviewEditor -> ThorgExtHost path:**
   - Should we keep this test with complex wiring, or remove it?
   - Current recommendation: Remove with comment explaining the coverage is in unit tests
   - The path still works when config is enabled; we just won't have automated E2E coverage

2. **Naming:** `emitEventsFromWebviewToNative` vs alternatives?
   - Current choice emphasizes "emit" (the action being controlled at source)
   - Alternative: `broadcastWebviewChangesToNative` (emphasizes the end result)
