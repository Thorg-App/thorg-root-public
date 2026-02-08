# IMPLEMENTOR PRIVATE STATE

## Current Understanding

### Problem
In `SerializableThrowable.kt` line 33:
```kotlin
values = throwable.values.map { it.toJson() }
```

This creates `List<String>` where each string is a JSON-encoded Val. When `SerializableThrowable` itself is serialized, these strings get JSON-encoded again, resulting in:
```json
"values": ["{\"value\":\"...\",\"type\":\"...\"}", ...]  // Double-encoded strings
```

Instead of:
```json
"values": [{"value":"...", "type":"..."}, ...]  // Proper JSON objects
```

### Root Cause
- `SerializableThrowable.values` is currently `List<String>`
- When populated, each `Val` is converted to JSON string via `it.toJson()`
- When the entire `SerializableThrowable` is serialized, these JSON strings are treated as regular strings and get escaped

### Solution
Change `SerializableThrowable.values` from `List<String>` to `List<SerializableVal>`:

1. `SerializableVal` is already `@Serializable` (line 26-35 of Val.kt)
2. `Val` already has `toSerializableVal()` method (line 102)
3. This will preserve the JSON structure without double-encoding

### Implementation Steps

1. **Update SerializableThrowable.kt**:
   - Change property type from `values: List<String>` to `values: List<SerializableVal>`
   - Change line 33 from `throwable.values.map { it.toJson() }` to `throwable.values.map { it.toSerializableVal() }`

2. **Update Tests**:
   - Fix existing tests that expect `List<String>` (lines 62-67, 79-84, 155, 164)
   - Add new test to verify JSON structure is not double-encoded
   - Ensure values are proper JSON objects in the serialized output

3. **Verify**:
   - Run existing tests to ensure they pass
   - Run new test to verify fix works

## Implementation Status

- [x] Analysis complete
- [x] Code changes made
- [x] Tests updated
- [x] Tests pass
- [x] Committed

## Notes

- Keep it simple: just change List<String> to List<SerializableVal>
- SerializableVal is already properly serializable
- This is a clean solution with no hacks
