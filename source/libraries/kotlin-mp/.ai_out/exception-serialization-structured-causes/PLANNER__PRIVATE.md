# PLANNER Private Context - Exception Serialization Structured Causes

## Key Discoveries

### Current Implementation Analysis
1. **SerializableThrowable** (`asgardCore/src/commonMain/kotlin/com/asgard/core/data/SerializableThrowable.kt`)
   - Uses `getStackTraceAsString(throwable)` which calls Guava's `Throwables.getStackTraceAsString()` on JVM
   - This returns the FULL stack trace including "Caused by:" sections as one big string
   - Fields: `className`, `stackTrace`, `message`, `values`

2. **getStackTraceAsString** implementations:
   - JVM: Uses Guava `Throwables.getStackTraceAsString(throwable)` - includes full cause chain
   - iOS: `TODO("Not yet implemented")`

3. **Existing Infrastructure**
   - `StackTraceElementInfo` exists in `asgardCore/src/commonMain/kotlin/com/asgard/core/util/StackTraceRetriever.kt`
   - Has: `className`, `methodName`, `fileName`, `lineNumber`
   - However, this is for getting CURRENT execution stack, not for formatting exception stack traces

4. **Kotlin MP Stack Trace Access**
   - `throwable.stackTrace` returns `Array<StackTraceElement>` on JVM
   - `throwable.stackTraceToString()` returns full trace including causes (like Java's printStackTrace)
   - On JVM, each `StackTraceElement` has: `className`, `methodName`, `fileName`, `lineNumber`

### Platform Considerations
- iOS implementation is TODO for both `getStackTraceAsString` and `getStackTraceRetriever`
- Need platform-specific implementation for extracting stack trace elements from Throwable
- Consider using `expect/actual` pattern for a new function

### Usage Analysis
- `SerializableThrowable` is used in:
  - `InstantiationErrorEvent` - initialization errors
  - `NoteProcessUnsuccessful` - note processing failures
  - `InitializationTracker` - tracking init errors
  - Tests verify stack trace contains exception class names

### Tests to Update
- `SerializableThrowableTest.kt` - main test file
- `MissingFrontMatterRequiredValueExceptionTest.kt` - checks stack trace omission
- `ThorgKernelImplNotParserThrowsIntegTest.kt` - checks stack trace contains error message

### Key Design Decision
Should the recursive `cause` field serialize the full cause chain?
- YES: This is the whole point of the restructuring - proper hierarchical representation

Should we keep the `stackTrace` as a String or change to structured list?
- KEEP AS STRING: Simpler, still human-readable, and changing to structured would require:
  - New data class for stack trace elements
  - More complex serialization
  - Potential platform compatibility issues
  - More JSON bloat

The key change is HOW we generate the string - only THIS exception's frames, not the full chain.

## Implementation Approach

### Option 1: Add `cause` field as recursive `SerializableThrowable?`
- Add `cause: SerializableThrowable? = null` field
- Modify `fromThrowable` to recursively convert cause chain
- Modify `getStackTrace` to only get THIS exception's frames (not cause chain)

### Stack Trace Extraction (Core Challenge)
Need a way to get only the current exception's stack frames:
1. **JVM**: Can use `throwable.stackTrace` array directly and format it
2. **iOS**: Need to implement (currently TODO)
3. **JS**: Not applicable (no JS target for this module)

### New expect/actual function needed:
```kotlin
// commonMain
expect fun formatExceptionStackTraceOnly(throwable: Throwable): String

// jvmMain
actual fun formatExceptionStackTraceOnly(throwable: Throwable): String {
    return throwable.stackTrace.joinToString("\n") { element ->
        "\tat ${element.className}.${element.methodName}(${element.fileName}:${element.lineNumber})"
    }
}
```

## Questions Resolved
- No TypeScript parsing of SerializableThrowable found in VSCode extension - likely just passed through as JSON
- Backward compatibility: Adding `cause` field with default null is backward compatible for new consumers
- Existing consumers that expect full trace in `stackTrace` field will get less info - this is the intended change

## Risks Identified
1. **Breaking change for existing log analysis**: Stack trace string format changes
2. **iOS not implemented**: Will need iOS implementation for completeness
3. **Test updates needed**: Several tests check stack trace content
