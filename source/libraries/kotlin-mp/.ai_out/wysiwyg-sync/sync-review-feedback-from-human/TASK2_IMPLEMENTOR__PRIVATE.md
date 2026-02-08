# TASK2: Convert status field to enum - Private Implementation Notes

## Plan

**Goal**: Replace String status field with a `MarkdownEditorChangeStatus` enum while maintaining backward-compatible wire format.

**Steps**:
1. [x] Read current implementation
2. [x] Research Micronaut Serde enum serialization patterns
3. [x] Create `MarkdownEditorChangeStatus` enum with @Serdeable and @JsonValue
4. [x] Update `MarkdownEditorChangeApiResponse` to use the enum
5. [x] Run integration test to verify backward compatibility

**Files to modify**:
- `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/data/response/vsc/MarkdownEditorChangeApiResponse.kt`

**Wire format requirements**:
- `"processed"` -> `PROCESSED`
- `"dropped_as_echo"` -> `DROPPED_AS_ECHO`
- `"validation_error"` -> `VALIDATION_ERROR`

## Implementation Notes

Using `@JsonValue` annotation on the enum to serialize to lowercase snake_case strings.
This maintains backward compatibility with existing clients expecting string values.

## Test Verification
```bash
./gradlew singleJvmTestAuto -PtestClass="com.thorg.server.controller.vsc.MarkdownEditorChangeControllerIntegTest"
```
