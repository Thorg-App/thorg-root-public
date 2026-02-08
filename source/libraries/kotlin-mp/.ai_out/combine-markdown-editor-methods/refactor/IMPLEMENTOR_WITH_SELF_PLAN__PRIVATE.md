# Task: Combine Markdown Editor Methods

## Status: COMPLETED

## Plan

**Goal**: Combine `handleChangeFromNativeEditor` and `handleChangeFromWebview` into single `handleChange(change, origin)` method.

**Steps**:
1. [x] Read all 4 files to understand current state
2. [x] Update interface - replace two methods with one
3. [x] Update implementation - replace two overrides with single method
4. [x] Update controller - simplify the when expression
5. [x] Update tests - change method calls and add origin parameter
6. [x] Run build to verify compilation
7. [x] Run tests to verify behavior
8. [x] Write documentation files

## Implementation Details

- Interface method signature: `suspend fun handleChange(change: MarkdownEditorChangeRequest, origin: MarkdownChangeOrigin): MarkdownEditorChangeResult`
- Tests use explicit origin based on what behavior they're testing:
  - NativeEditor for tests that verify no file write
  - WebviewEditor for tests that verify file write happens

## Verification

- Build: `./gradlew thorgCore:compileKotlinJvm :kotlin-jvm:thorgServer:compileKotlin` - SUCCESS
- Tests: `./gradlew singleJvmTestAuto -PtestClass="com.thorg.core.kernel.impl.internalApi.vsc.ThorgMarkdownEditorModelImplTest"` - SUCCESS (5 tests)
