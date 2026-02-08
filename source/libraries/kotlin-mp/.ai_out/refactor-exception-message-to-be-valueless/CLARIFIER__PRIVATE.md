# CLARIFIER Private Analysis

## Current State Analysis

### Properties in AsgardBaseException:
1. **`message`** (inherited from RuntimeException): Currently set to formatted message with values in non-release builds via `ExceptionMessageUtil.formatMessageAddingValuesInNonRelease()`
2. **`valuelessMessage`**: Stores the original message without values
3. **`valuelessUserMessage`**: Always null in base class, intended for user-facing messages (used in MessageWithValues)
4. **`values`**: List of Val objects

### Current Usage Patterns:

#### How exceptions are logged:
- Exceptions are logged via `Throwable.toVal()` -> `Val(throwable, ValType.THROWABLE_KT)`
- When serialized, Val converts throwable to `SerializableThrowable`
- `SerializableThrowable.fromThrowable()` uses `throwable.message` (the formatted one!)
- So currently: logs include the formatted message with values in non-release builds

#### How valuelessMessage is used:
- Used in `toUserMessage()`: returns `valuelessUserMessage ?: valuelessMessage`
- Only 2 test usages found checking `valuelessMessage` directly

#### How valuelessUserMessage is used:
- Set via `MessageWithValues` constructor
- Used in `toUserMessage()` as fallback before valuelessMessage
- Found 2 real usages in VisitHistoryExceptions.kt

### toString() behavior:
- Currently uses `message` (formatted) in output
- In TEST_BUILD, also shows values separately
- Includes cause stack trace

## Key Ambiguities Identified

### 1. Impact on SerializableThrowable
**Current:** Uses `throwable.message` which is formatted with values in non-release
**After refactor:** Would use valueless message

**Question:** Should SerializableThrowable continue showing formatted message with values for debugging, or use valueless?

### 2. toString() Behavior
**Current:** Shows formatted message + values separately in test builds
**After refactor:** toString() would show valueless message + values separately

**Question:** Is this acceptable? Any code relying on toString() having formatted message?

### 3. ExceptionMessageUtil.formatMessageAddingValuesInNonRelease Usage
**Current:** Used to create formatted message for RuntimeException constructor
**After refactor:** What happens to this functionality?

Options:
a) Keep it but only use it in toString() or a separate property like `formattedMessage`?
b) Remove it entirely since values are logged separately anyway?
c) Keep it for debugging in non-release builds in toString()?

### 4. MessageWithValues.valuelessUserMessage
**Current:** MessageWithValues has `valuelessUserMessage` parameter that gets passed to AsgardBaseException
**After refactor:** If AsgardBaseException.valuelessUserMessage is removed, where does this go?

Options:
a) Remove from MessageWithValues too?
b) Keep in MessageWithValues but handle differently in AsgardBaseException constructor?
c) MessageWithValues becomes just message + values?

### 5. RuntimeException.message Behavior
**Current:** Passed formatted message to super()
**After refactor:** Pass valueless message to super()

**Question:** Any external code (non-Asgard exceptions, Java interop, etc.) relying on RuntimeException.message having formatted values?

### 6. Debugging Experience
**Current:** In non-release builds, exception.message shows values inline (JSON format)
**After refactor:** Would need to look at exception.values separately or check toString()

**Question:** Is this debugging experience degradation acceptable? Should we provide alternative like `formattedMessage` property or `toFormattedString()` method?

## Migration Concerns

### Breaking Changes:
1. Any code accessing `.message` directly will get different content
2. Any code using `SerializableThrowable` will get valueless messages
3. Tests checking exception messages will need updates

### Non-Breaking:
1. Values are already stored separately
2. Logging via Val already handles exception separately
3. toUserMessage() already uses valuelessMessage as fallback
