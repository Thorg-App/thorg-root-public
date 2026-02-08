# Implementation Plan - Refactor Exception Message to be Valueless

## Current State Analysis

### Key Files Identified
1. **AsgardBaseException.kt** - Main exception class
   - Has `valuelessMessage` property (line 27)
   - Has `valuelessUserMessage` property (line 31)
   - Constructor passes formatted message to super() (line 65)
   - toUserMessage() uses valuelessMessage and valuelessUserMessage (lines 89-93)

2. **MessageWithValues.kt** - Message container
   - Has `valuelessUserMessage` parameter (line 13)
   - Two constructors use this parameter (lines 15-18)

3. **SerializableThrowable.kt** - Serialization
   - Already uses `throwable.message` (line 33) - Good!
   - No changes needed here

4. **Usage in tests**:
   - DocNoteIdParserTest.kt - 2 references to `.valuelessMessage`

### Implementation Steps

#### Step 1: Update AsgardBaseException
- Remove `valuelessMessage` property declaration (line 27)
- Remove `valuelessUserMessage` property declaration (line 31)
- Change constructor to pass valueless message to super() instead of formatted message
- Keep values formatting in toString() for debugging

#### Step 2: Update toUserMessage() extension
- Change from `valuelessUserMessage ?: valuelessMessage` to just `message`

#### Step 3: Update MessageWithValues
- Remove `valuelessUserMessage` parameter from data class
- Remove constructor that accepts `valuelessUserMessage`
- Keep simple constructor that only takes message and values

#### Step 4: Update test usages
- DocNoteIdParserTest.kt: Replace `.valuelessMessage` with `.message`

#### Step 5: Build and test
- Run build to catch any other broken references
- Fix any test failures

## Expected Changes Summary

### AsgardBaseException Changes
- `message` property (inherited) will now contain valueless message
- `toString()` will continue to format values for debugging
- No more duplicate message storage

### MessageWithValues Changes
- Simpler API with just message and values
- No separate user message

### SerializableThrowable
- No changes needed (already uses message correctly)

## Risks
- Tests that assert on formatted message content will break
- Need to verify SerializableThrowable behavior doesn't change (it should be fine)

---

## ITERATION 2 - Fixing Missed File

### Issue Found
During implementation review, it was discovered that `VisitHistoryExceptions.kt` was not updated during the initial refactoring, causing a build failure.

### Root Cause
The file was not included in the initial search for usages of `valuelessUserMessage` parameter.

### Fix Applied
Updated both exception classes in `VisitHistoryExceptions.kt`:
1. `VisitHistoryWriteFailedException` - Used user-friendly message "Failed to record visit history. Please check disk space and permissions."
2. `InvalidNoteIdForVisitHistoryException` - Used user-friendly message "The specified note could not be found."

### Verification
- ✅ thorgServer module compiles successfully
- ✅ All JVM tests pass (BUILD SUCCESSFUL)
- ✅ No remaining references to `valuelessUserMessage` in source code
