# PLANNER Private Context: new-note-file-friendliness

## Status: PLAN COMPLETE (v1.1) - READY FOR IMPLEMENTATION

## Revision History

| Version | Action |
|---------|--------|
| 1.0 | Initial plan created |
| 1.1 | Addressed reviewer feedback |

## Feedback Review Summary

### Feedback 1: Test location `commonTest` vs `jvmTest`
- **Decision**: ACCEPTED
- **Evidence gathered**:
  - Checked `asgardCore.build.gradle.kts` - has both `commonTest` and `jvmTest` source sets
  - Found `FileExtensionTest.kt` in `commonTest` - existing pattern for file-related pure logic tests
  - `FileNameValidation` is pure logic in `commonMain` with no JVM dependencies
- **Conclusion**: Tests belong in `commonTest` for consistency with existing patterns

### Feedback 2: Control characters (0x00-0x1F)
- **Decision**: ACCEPTED
- **Rationale**:
  - Control characters are forbidden in file names on all platforms
  - Simple implementation: `char.code < 32`
  - High robustness value for low complexity cost
  - Handles edge cases like pasted text with embedded tabs/newlines

## Research Summary

### Codebase Exploration
- Searched for existing file name validation abstractions - none found
- Located `NewNoteInSearchEligibilityChecker` at `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/NewNoteInSearchEligibilityChecker.kt`
- Confirmed no existing tests for this class
- Reviewed module structure: `asgardCore` is lower-level, `thorgCore` depends on it
- Confirmed test patterns use `DescribeSpec` for commonTest, `AsgardDescribeSpec` for jvmTest

### Key Findings
1. `NoteNameUtil` handles name parsing, not validation
2. `FilePath` handles path operations, not name validation
3. Library constraint: `thorg` -> `asgard` is allowed, reverse is not
4. File location for new abstraction: `asgardCore/src/commonMain/kotlin/com/asgard/core/file/FileNameValidation.kt`

### Cross-Platform Constraints Researched
- Windows: `< > : " / \ | ? *` forbidden, no trailing `.` or space, reserved names
- macOS: `: /` forbidden
- Linux: `/` and null forbidden
- All: ASCII 0x00-0x1F (control characters) forbidden
- Union set: `< > : " / \ | ? *` + control characters

## Design Decisions Made

1. **Placement**: `asgardCore` - because file name validation is general-purpose
2. **Style**: Object with companion functions (stateless utility)
3. **Scope**: Focused on the four requirements (forbidden chars, control chars, trailing `.`, trailing space)
4. **Not included**: Windows reserved names (CON, PRN, etc.) - low ROI edge case

## Plan Output
Written to: `.ai_out/new-note-file-friendliness/PLANNER__PUBLIC.md`

## Implementation Ready
All four phases documented with:
- Clear goals
- Components affected
- Key steps
- Dependencies
- Verification criteria
- Test cases

## Notes for Implementor
- Tests for `FileNameValidation` go in `commonTest` (not `jvmTest`)
- Tests for `NewNoteInSearchEligibilityChecker` go in `jvmTest` (per CLAUDE.md for non-Shared/non-NodeJS)
- Use data-driven tests for forbidden character testing to reduce duplication
- NoteNameIndex can be mocked/faked for NewNoteInSearchEligibilityChecker unit tests
- Control character check is simple: `char.code < 32`
