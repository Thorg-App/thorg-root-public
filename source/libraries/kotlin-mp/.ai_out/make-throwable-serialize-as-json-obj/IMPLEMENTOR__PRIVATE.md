# IMPLEMENTOR PRIVATE - make-throwable-serialize-as-json-obj

## Implementation Summary

Successfully fixed the serialization of Val objects with ValType.THROWABLE to serialize as JSON objects instead of stringified/escaped JSON.

## Changes Made

### 1. Code Change in Val.kt

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/data/value/Val.kt`

**Line 116** - Changed from:
```kotlin
valType == ValType.THROWABLE -> JsonPrimitive(safelyThrowableToJson())
```

To:
```kotlin
valType == ValType.THROWABLE -> Json.parseToJsonElement(safelyThrowableToJson())
```

**Rationale**: This change aligns the throwable serialization behavior with how `AsgardSerializable` objects are handled (see lines 122-129). Instead of wrapping the JSON string as a JsonPrimitive (which escapes it), we parse it into a JsonElement so it becomes a proper JSON object in the output.

### 2. Test Added in ValTest.kt

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/asgardCore/src/jvmTest/kotlin/com/asgard/core/data/ValTest.kt`

**Added new test** at lines 151-169:
```kotlin
it("Should serialize throwable as JSON object not escaped JSON string") {
  val exception = RuntimeException("Test error message")
  val val1 = Val(exception, ValType.THROWABLE)

  val json = val1.toJson()

  // Verify it's valid JSON
  json.shouldBeValidJson()

  // Verify the value field contains a JSON object (not an escaped string)
  // If it were escaped, we'd see: "value":"{\"class\":..."
  // But we want: "value":{"class":...
  json.shouldContain(""""value":{"class":""")
  json.shouldNotContain(""""value":"{\"class\"""")

  // Verify the structure includes expected fields as objects
  json.shouldContain(""""class":"java.lang.RuntimeException"""")
  json.shouldContain(""""message":"Test error message"""")
}
```

**Rationale**: This test explicitly verifies that the value field contains a JSON object (not an escaped string). The existing test "Should serialize stack trace of exception" uses `shouldContain` which works regardless of escaping, so we needed a more specific test.

## Testing Results

All tests pass:
- `ValTest` - All tests passing including the new test
- `SerializableThrowableTest` - All tests passing (no changes needed)
- `asgardCore:jvmTest` - All module tests passing

## Before vs After

### Before (Escaped JSON String)
```json
{
  "value": "{\"class\":\"java.lang.RuntimeException\",\"message\":\"Test error\",...}",
  "type": "THROWABLE"
}
```

### After (JSON Object)
```json
{
  "value": {
    "class": "java.lang.RuntimeException",
    "message": "Test error",
    "stackTrace": "...",
    "values": []
  },
  "type": "THROWABLE"
}
```

## Implementation Notes

- The fix was straightforward and followed the existing pattern in the codebase
- No breaking changes to API surface
- Consistent with how other serializable values (AsgardSerializable) are handled
- All existing tests continue to pass
- The change is minimal and focused on the specific issue
