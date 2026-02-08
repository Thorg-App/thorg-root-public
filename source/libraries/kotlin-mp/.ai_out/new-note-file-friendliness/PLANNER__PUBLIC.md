# Implementation Plan: new-note-file-friendliness

## Revision History

| Version | Date | Changes |
|---------|------|---------|
| 1.0 | 2026-01-22 | Initial plan |
| 1.1 | 2026-01-22 | Addressed reviewer feedback (see below) |

### Feedback Disposition (v1.1)

| Feedback | Decision | Rationale |
|----------|----------|-----------|
| **Test location should be `commonTest`** | **ACCEPTED** | Evidence shows `asgardCore` uses `commonTest` for pure logic tests (e.g., `FileExtensionTest.kt`). Since `FileNameValidation` is platform-independent code in `commonMain`, tests belong in `commonTest`. |
| **Add control character validation (0x00-0x1F)** | **ACCEPTED** | Control characters are forbidden in file names on all platforms. Users could paste text with embedded control characters. Simple addition (`char.code < 32`) with high robustness value. |

---

## Problem Understanding

### Goal
Enhance `NewNoteInSearchEligibilityChecker` to prevent creating notes with invalid names that would fail as file paths across operating systems.

### Requirements
A note should NOT be eligible for new note creation if the search string:
1. Contains characters not allowed in file paths across all operating systems (Windows, macOS, Linux)
2. Contains ASCII control characters (0x00-0x1F) [ADDED in v1.1]
3. Ends with `.` (period)
4. Ends with ` ` (space)

### Assumptions
1. The validation applies to the `searchString` from `SimpleSearchRequestUI.searchString`
2. We are validating the note **name** portion, not a full file path
3. The validation should be cross-platform safe (most restrictive character set)

---

## Research Findings

### Existing Abstractions
- **No existing file name validation abstraction found** in either `asgardCore` or `thorgCore`
- `NoteNameUtil` exists but handles note name parsing (parent extraction, title extraction), not validation
- `FilePath` interface handles paths but doesn't provide name validation

### Cross-Platform File Name Constraints

| OS | Forbidden Characters | Additional Restrictions |
|---|---|---|
| **Windows** | `< > : " / \ | ? *` | Cannot end with `.` or space; reserved names (CON, PRN, AUX, NUL, COM1-9, LPT1-9) |
| **macOS** | `:` `/` | Names starting with `.` are hidden |
| **Linux** | `/` `\0` (null) | Names starting with `.` are hidden |
| **All** | ASCII 0x00-0x1F (control chars) | Not representable in file names |

**Union of forbidden characters (cross-platform):**
```
< > : " / \ | ? *
```

**Additional cross-platform rules:**
- Cannot contain ASCII control characters (0x00-0x1F)
- Cannot end with `.` (period)
- Cannot end with ` ` (space)
- Empty name not allowed
- Note: Windows reserved names (CON, PRN, etc.) are edge cases we could optionally handle

---

## High-Level Architecture

### Component Placement Decision

**Option A (Recommended): Place in `asgardCore/src/commonMain`**
- Location: `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`
- Rationale:
  - File name validation is a general-purpose utility
  - Follows library dependency constraints (`asgard` is lower level, `thorg` depends on it)
  - Can be reused elsewhere in the codebase
  - Belongs conceptually with other file utilities

**Option B: Place in `thorgCore`**
- Would keep it closer to usage
- But file name validation is general-purpose, not thorg-specific

**Recommendation: Option A** - Create abstraction in `asgardCore` for reusability and correct layering.

### Data Flow

```
SimpleSearchRequest.originalSearchRequest.searchString
           |
           v
NewNoteInSearchEligibilityChecker.isEligible()
           |
           +--> areThereNoNotesWithSameName() [existing]
           |
           +--> isFileFriendlyName() [NEW]
           |
           v
       Boolean result (AND of both checks)
```

---

## Implementation Phases

### Phase 1: Create `FileNameValidation` Abstraction

**Goal:** Create a focused, reusable utility for cross-platform file name validation.

**Components Affected:**
- `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt` (new)

**Key Steps:**
1. Create `FileNameValidation` object with companion functions
2. Define constant set of forbidden characters
3. Implement `isFileFriendlyName(name: String): Boolean`
4. Implement `containsForbiddenCharacters(name: String): Boolean` (internal helper)
5. Implement `hasControlCharacters(name: String): Boolean` (internal helper) [ADDED in v1.1]
6. Implement `endsWithForbiddenSuffix(name: String): Boolean` (internal helper)

**Interface Contract:**
```kotlin
/**
 * Cross-platform file name validation utilities.
 *
 * Validates that a name can be used as a file name across
 * Windows, macOS, and Linux file systems.
 */
object FileNameValidation {
    /**
     * Checks if the given name is valid as a file name across all platforms.
     *
     * @param name The potential file name to validate
     * @return true if the name is valid across all platforms, false otherwise
     */
    fun isFileFriendlyName(name: String): Boolean
}
```

**Dependencies:** None

**Verification:** Unit tests pass (see Phase 2)

---

### Phase 2: Unit Tests for `FileNameValidation`

**Goal:** Comprehensive test coverage for the new abstraction.

**Components Affected:**
- `asgardCore/src/commonTest/kotlin/com/asgard/core/file/FileNameValidationTest.kt` (new) [CHANGED in v1.1: was jvmTest]

**Key Steps:**
1. Create test class extending `DescribeSpec` (standard for commonTest)
2. Test valid names (positive cases)
3. Test each forbidden character individually
4. Test names with control characters [ADDED in v1.1]
5. Test names ending with `.`
6. Test names ending with ` ` (space)
7. Test edge cases (empty string, whitespace only)
8. Test mixed cases (valid + invalid characters)

**Test Cases (data-driven where appropriate):**

```
GIVEN valid names
  WHEN isFileFriendlyName called
  THEN returns true
  - "my-note"
  - "my.note.name" (dots in middle are OK)
  - "note with spaces" (spaces in middle are OK)
  - "note123"
  - "a"

GIVEN names with forbidden characters
  WHEN isFileFriendlyName called
  THEN returns false
  - "note<bad" (<)
  - "note>bad" (>)
  - "note:bad" (:)
  - "note\"bad" (")
  - "note/bad" (/)
  - "note\\bad" (\)
  - "note|bad" (|)
  - "note?bad" (?)
  - "note*bad" (*)

GIVEN names with control characters [ADDED in v1.1]
  WHEN isFileFriendlyName called
  THEN returns false
  - "note\ttab" (tab - 0x09)
  - "note\nnewline" (newline - 0x0A)
  - "note\u0000null" (null - 0x00)
  - "note\u001Fcontrol" (unit separator - 0x1F)

GIVEN names ending with period
  WHEN isFileFriendlyName called
  THEN returns false
  - "note."
  - "note.name."

GIVEN names ending with space
  WHEN isFileFriendlyName called
  THEN returns false
  - "note "
  - "note name "

GIVEN edge cases
  WHEN isFileFriendlyName called
  THEN returns false for invalid
  - "" (empty)
  - "   " (whitespace only)
```

**Dependencies:** Phase 1

**Verification:** All tests pass

---

### Phase 3: Integrate into `NewNoteInSearchEligibilityChecker`

**Goal:** Wire the new validation into the eligibility checker.

**Components Affected:**
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

**Key Steps:**
1. Add import for `FileNameValidation`
2. Create new private method `isFileFriendlyName(simpleSearchRequest: SimpleSearchRequest): Boolean`
3. Modify `isEligible()` to check both conditions (existing AND new)

**Modified Logic:**
```kotlin
suspend fun isEligible(simpleSearchRequest: SimpleSearchRequest): Boolean {
    return areThereNoNotesWithSameName(simpleSearchRequest)
        && isFileFriendlyName(simpleSearchRequest)
}

private fun isFileFriendlyName(simpleSearchRequest: SimpleSearchRequest): Boolean {
    val searchString = simpleSearchRequest.originalSearchRequest.searchString
    return FileNameValidation.isFileFriendlyName(searchString)
}
```

**Dependencies:** Phase 1

**Verification:** Unit tests pass (see Phase 4)

---

### Phase 4: Unit Tests for `NewNoteInSearchEligibilityChecker`

**Goal:** Test the enhanced eligibility checker behavior.

**Components Affected:**
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt` (new)

**Key Steps:**
1. Create test class extending `AsgardDescribeSpec`
2. Create mock/fake `NoteNameIndex` for isolation
3. Test that existing name check still works
4. Test that file-unfriendly names are rejected
5. Test that both conditions must pass

**Test Cases:**

```
GIVEN note name already exists in index
  WHEN isEligible called
  THEN returns false

GIVEN note name does not exist AND name is file-friendly
  WHEN isEligible called
  THEN returns true

GIVEN note name does not exist BUT name contains forbidden character
  WHEN isEligible called
  THEN returns false
  - Test with ":"
  - Test with "/"

GIVEN note name does not exist BUT name contains control character [ADDED in v1.1]
  WHEN isEligible called
  THEN returns false
  - Test with tab

GIVEN note name does not exist BUT name ends with period
  WHEN isEligible called
  THEN returns false

GIVEN note name does not exist BUT name ends with space
  WHEN isEligible called
  THEN returns false
```

**Dependencies:** Phase 3

**Verification:** All tests pass

---

## Technical Considerations

### Character Set
Using the most restrictive character set (union of all platform restrictions):
```kotlin
private val FORBIDDEN_CHARS = setOf('<', '>', ':', '"', '/', '\\', '|', '?', '*')

// Control character check [ADDED in v1.1]
private fun isControlCharacter(char: Char): Boolean = char.code < 32
```

### Performance
- O(n) where n = length of name string
- Single pass through string for character checking
- Minimal overhead - simple character set membership tests and code comparison

### Edge Cases Considered
1. **Empty string**: Invalid (cannot be a file name)
2. **Whitespace-only string**: Invalid (would trim to empty or cause issues)
3. **Single character**: Valid if not in forbidden set and not a control character
4. **Multiple forbidden characters**: First one found is enough to invalidate
5. **Dots in middle of name**: Valid (e.g., "note.name" is fine, only trailing `.` is forbidden)
6. **Control characters**: Invalid (0x00-0x1F including tab, newline, etc.) [ADDED in v1.1]

### NOT Handling (Intentional Scope Limitation)
- Windows reserved names (CON, PRN, AUX, NUL, COM1-9, LPT1-9) - edge case, low ROI
- Maximum path length restrictions - handled elsewhere at file creation time
- Unicode/encoding edge cases - standard platform handling sufficient

---

## Testing Strategy

### Unit Test Coverage
| Component | Test File | Location | Coverage |
|---|---|---|---|
| `FileNameValidation` | `FileNameValidationTest.kt` | `commonTest` | All validation rules, edge cases |
| `NewNoteInSearchEligibilityChecker` | `NewNoteInSearchEligibilityCheckerTest.kt` | `jvmTest` | Integration of both checks |

### Test Patterns
- Use `DescribeSpec` base class for commonTest (no JVM-specific base)
- Use `AsgardDescribeSpec` base class for jvmTest
- GIVEN/WHEN/THEN structure
- Data-driven tests for forbidden characters (avoid duplication)
- One assert per `it` block where practical

### Integration Testing
- Existing search integration tests will indirectly exercise this
- No new integration tests needed - this is pure logic

---

## Acceptance Criteria

### Functional
- [ ] Names containing `< > : " / \ | ? *` are rejected
- [ ] Names containing ASCII control characters (0x00-0x1F) are rejected [ADDED in v1.1]
- [ ] Names ending with `.` are rejected
- [ ] Names ending with ` ` (space) are rejected
- [ ] Empty names are rejected
- [ ] Valid names that don't exist in index are accepted
- [ ] Existing names continue to be rejected (regression test)

### Quality
- [ ] All unit tests pass
- [ ] No errors/warnings in build
- [ ] Code follows project conventions (SRP, DRY, explicit naming)
- [ ] KDoc on public API

---

## Open Questions / Decisions Needed

None - requirements are clear and approach is straightforward.

---

## Files to Create/Modify

### New Files
1. `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`
2. `asgardCore/src/commonTest/kotlin/com/asgard/core/file/FileNameValidationTest.kt` [CHANGED in v1.1: was jvmTest]
3. `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityCheckerTest.kt`

### Modified Files
1. `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`

---

## Estimated Implementation Effort

| Phase | Complexity | Estimated Effort |
|---|---|---|
| Phase 1: FileNameValidation | Low | ~15 min |
| Phase 2: FileNameValidation tests | Low | ~25 min (includes control char tests) |
| Phase 3: Checker integration | Low | ~10 min |
| Phase 4: Checker tests | Medium | ~25 min |
| **Total** | | **~1.25 hours** |

---

## Implementation Readiness

**STATUS: READY FOR IMPLEMENTATION**

All reviewer feedback has been addressed. The plan is complete and can proceed to implementation.
