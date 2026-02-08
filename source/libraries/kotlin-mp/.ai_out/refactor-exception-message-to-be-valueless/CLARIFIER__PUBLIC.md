# Clarification Results - Refactor Exception Message to be Valueless

## Human Decisions (RESOLVED)

### 1. Value-formatting functionality
**Decision: Option C** - Keep it only in `toString()` for debugging
- Remove formatting from `exception.message` (inherited from RuntimeException)
- Keep formatted output in `toString()` for debugging purposes

### 2. MessageWithValues.valuelessUserMessage
**Decision: Option A** - Remove it entirely
- Use `message` for both internal and user-facing purposes
- `message` will now be valueless by default

### 3. SerializableThrowable behavior
**Decision: Option A** - Use valueless message
- SerializableThrowable will receive valueless message
- Values are already stored separately in `values` field
```kotlin
data class SerializableThrowable(
  val message: String,        // Will be valueless
  val values: List<SerializableVal>
)
```

### 4. Known dependencies
- Possibly some tests that rely on formatted message behavior
- Nothing user-facing
- **Action**: Run build to verify and fix any broken tests

### 5. toString() behavior
**Decision**: Yes, include formatted values for debugging
- `toString()` should continue to show formatted values for easier debugging

## Implementation Approach

Based on these decisions:

1. **Remove properties**:
   - `valuelessMessage` (redundant, use `message`)
   - `valuelessUserMessage` (redundant, use `message`)

2. **Change constructor**:
   - Pass valueless message to `super()` instead of formatted message
   - Store values separately

3. **Update toString()**:
   - Keep current behavior showing formatted values for debugging
   - Use `message` instead of `valuelessMessage`

4. **Update MessageWithValues**:
   - Remove `valuelessUserMessage` parameter
   - Use `message` for user-facing text

5. **Update all call sites**:
   - Replace references to `valuelessMessage` with `message`
   - Replace references to `valuelessUserMessage` with `message`
   - Update MessageWithValues usage

6. **Testing**:
   - Run full build to catch any broken tests
   - Fix test assertions that check for formatted messages
   - Verify existing tests pass
