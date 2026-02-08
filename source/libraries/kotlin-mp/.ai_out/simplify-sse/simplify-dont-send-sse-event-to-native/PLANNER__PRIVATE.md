# PLANNER Private Notes: SSE Config Flag Implementation (REPLAN)

## Session Context
- Branch: `simplify-dont-send-sse-event-to-native`
- Date: 2026-01-30
- Task: Replan based on user feedback - stop event at source, no YAML

## User Feedback Summary
1. **Don't use application.yml** - requires tribal knowledge
2. **Stop event at source** - not just filtering at SSE level
3. **Use ThorgTestContext** - keep config in code, not YAML

## Key Files Analyzed

### Event Emission Source
1. **ThorgMarkdownEditorModelImpl.kt**
   - Path: `thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`
   - Lines 105-112: Unconditionally emits `MarkdownContentChangedEvent`
   - This is WHERE to add the conditional logic

### Current Implementation (to be refactored)
2. **SseConfig.kt** - DELETE entire file
   - Path: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/config/SseConfig.kt`

3. **application.yml** - REMOVE thorg.sse section
   - Path: `kotlin-jvm/thorgServer/src/main/resources/application.yml`

4. **application-test.yml** - DELETE entire file
   - Path: `kotlin-jvm/thorgServer/src/test/resources/application-test.yml`

5. **MarkdownContentChangedSseTranslator.kt** - REMOVE SseConfig dependency
   - Path: `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/sse/MarkdownContentChangedSseTranslator.kt`

### Test Infrastructure (for config injection)
6. **ThorgTestContext.kt**
   - Path: `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/kernelForTest/ThorgTestContext.kt`
   - Has `configOverrides: ConfigOverrides` property

7. **ConfigOverrides**
   - Path: `thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/kernelForTest/ThorgKernelForTestsFactory.kt`
   - Currently only has `visitationHistoryConfig`
   - ADD new property for SSE config

## Architecture Decision: Where to Put Config

### Option A: Add to ConfigOverrides (Test-only)
- Pros: Follows existing pattern, minimal changes
- Cons: Only for tests, production has no override mechanism

### Option B: Create MarkdownEditorConfig in thorgCore
- Pros: Can be used in production AND tests
- Cons: Slightly more work

### Decision: Option B
Reasoning: We need the config in `thorgCore` because that's where `ThorgMarkdownEditorModelImpl` lives.
The config should be injectable via constructor (manual DI pattern used in this codebase).

## Wiring Investigation

Need to trace: How does config get from ThorgTestContext to ThorgMarkdownEditorModelImpl?

This will be investigated by implementor when wiring.

## Files to Change Summary

| Action | File | Notes |
|--------|------|-------|
| CREATE | `thorgCore/.../kernel/config/MarkdownEditorConfig.kt` | New config class |
| MODIFY | `thorgCore/.../ThorgMarkdownEditorModelImpl.kt` | Add config, conditional emit |
| MODIFY | `thorgCoreTestTools/.../ThorgKernelForTestsFactory.kt` | Add to ConfigOverrides |
| MODIFY | Wiring code (TBD) | Wire config through |
| MODIFY | `kotlin-jvm/thorgServer/.../MarkdownContentChangedSseTranslator.kt` | Remove SseConfig |
| DELETE | `kotlin-jvm/thorgServer/.../config/SseConfig.kt` | No longer needed |
| DELETE | `kotlin-jvm/thorgServer/src/test/resources/application-test.yml` | No longer needed |
| MODIFY | `kotlin-jvm/thorgServer/src/main/resources/application.yml` | Remove thorg.sse |
| MODIFY | Tests | Update accordingly |
