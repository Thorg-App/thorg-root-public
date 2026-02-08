# Completed: Combine Markdown Editor Methods

## What was done

Combined two interface methods (`handleChangeFromNativeEditor` and `handleChangeFromWebview`) into a single unified method `handleChange(change, origin)` in `ThorgMarkdownEditorModel`.

**Changes:**
- Replaced two separate methods with one parameterized method
- Interface now has: `suspend fun handleChange(change: MarkdownEditorChangeRequest, origin: MarkdownChangeOrigin): MarkdownEditorChangeResult`
- Updated implementation to delegate directly to `handleChangeInternal`
- Simplified controller code by removing `when` expression
- Updated all tests to use new method signature with explicit origin parameter

## Files modified

1. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/itnernalApi/vsc/ThorgMarkdownEditorModel.kt`**
   - Replaced two methods with single `handleChange(change, origin)` method
   - Updated KDoc to be generic (not specific to native/webview)
   - Preserved anchor point annotation

2. **`thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImpl.kt`**
   - Replaced two override methods with single `handleChange` that delegates to `handleChangeInternal`

3. **`kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/vsc/MarkdownEditorChangeController.kt`**
   - Simplified `handleChange` method by removing `when` expression
   - Now calls `thorgKernel.api.vsc.markdownEditor.handleChange(internalRequest, origin)` directly

4. **`thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/impl/internalApi/vsc/ThorgMarkdownEditorModelImplTest.kt`**
   - Added import for `MarkdownChangeOrigin`
   - Updated all test calls to use new method signature with explicit origin parameter

## Tests

- All 5 tests in `ThorgMarkdownEditorModelImplTest` pass
- `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.impl.internalApi.vsc.ThorgMarkdownEditorModelImplTest"` - BUILD SUCCESSFUL

## Notes

- Anchor points were preserved (`anchor_point.zRaloDbQbPVuUIxn9gx3oxDi.E` on interface, `anchor_point.w74s9keuk4Cs2VnixfjVCizA.E` on implementation)
- This is a clean refactoring with no behavior changes - just API simplification
- The controller still maintains two separate HTTP endpoints for clarity, they just call the same unified model method
