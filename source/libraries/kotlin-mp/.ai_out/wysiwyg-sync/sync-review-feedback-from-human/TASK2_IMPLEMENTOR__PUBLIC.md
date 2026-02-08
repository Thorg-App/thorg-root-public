# TASK2: Convert status field to enum in MarkdownEditorChangeApiResponse

## Completed

**Human Review Feedback**: "Use an enum here." for the status field.

## What was done

- Created `MarkdownEditorChangeStatus` enum with three values: `PROCESSED`, `DROPPED_AS_ECHO`, `VALIDATION_ERROR`
- Used `@JsonValue` annotation to serialize enum values to lowercase snake_case strings (e.g., `"processed"`, `"validation_error"`)
- Updated `MarkdownEditorChangeApiResponse.status` from `String` to `MarkdownEditorChangeStatus`
- Removed the private `STATUS_*` constants (replaced by enum values)
- Applied `@Serdeable` annotation to the enum for Micronaut serialization support

## Files modified

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponse.kt`

## Wire format compatibility

The wire format remains unchanged:
- Before: `{"status": "validation_error", "message": "..."}`
- After: `{"status": "validation_error", "message": "..."}` (identical)

The `@JsonValue` annotation on `toWireValue()` ensures the enum serializes to its lowercase snake_case string representation.

## Tests

Integration test passed:
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.vsc.MarkdownEditorChangeControllerIntegTest"
# BUILD SUCCESSFUL
```

## Code snippet

```kotlin
@Serdeable
enum class MarkdownEditorChangeStatus(
    private val wireValue: String,
) {
    PROCESSED("processed"),
    DROPPED_AS_ECHO("dropped_as_echo"),
    VALIDATION_ERROR("validation_error"),
    ;

    @JsonValue
    fun toWireValue(): String = wireValue
}

@Serdeable
data class MarkdownEditorChangeApiResponse(
    val status: MarkdownEditorChangeStatus,
    val message: String,
)
```
