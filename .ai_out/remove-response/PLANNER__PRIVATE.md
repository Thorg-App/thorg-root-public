# PLANNER Private State - Remove Response from Visit Event Recording

## Investigation Summary

### Current State Analysis

**Backend (Kotlin/Micronaut)**:
- **Controller**: `ControllerVisitHistory.kt` - Implements `recordVisitEvent()` that returns `RecordVisitEventResponse`
- **Interface**: `VisitHistoryOperations.kt` - Defines the return type as `RecordVisitEventResponse`
- **Path constant**: `ServerInterfaceConstants.kt` - `RECORD_EVENT_BY_PATH = "/record-event/by-note-path"`
- **Response types**:
  - `RecordVisitEventResponse.kt` - Contains `status` and `technicalDetails`
  - `RecordVisitEventStatus.kt` - Enum with 6 values (ALREADY_INDEXED, NEWLY_INDEXED, NOT_MARKDOWN, NOT_IN_VAULT, PARSE_FAILED, FILE_NOT_FOUND)

**Frontend (TypeScript)**:
- **Client interface**: `ThorgServerClient.ts` - Defines `recordVisitEventByNotePath()` returning `Promise<RecordVisitEventResponse>`
- **Client impl**: `ThorgServerClientImpl.ts` - Implements the call, logs response but doesn't use it functionally
- **Response types**: Mirror Kotlin types in TypeScript
- **Call sites**:
  - `FocusNoteChangeHandlerSendToServer.ts` - Fire-and-forget pattern, catches errors but doesn't handle response
  - Other call sites also don't use response

**CLI Script**:
- `thorg_record_visit_event.sh` - Calls the endpoint using curl

**Tests**:
- `ControllerVisitHistoryIntegTest.kt` - Multiple tests verify response status values
- Various TypeScript tests mock the response

### Key Insights

1. **Response is not functionally used**: All call sites use fire-and-forget pattern. The response is logged for debugging but has no behavioral impact.

2. **Implementation already enqueues silently**: The backend already enqueues events internally via `scheduleVisitEventForRecord()`. The response is purely informational.

3. **Response is valuable for debugging**: Technical details help understand what happened (indexing status, errors), but this is only needed during development/troubleshooting.

4. **Path change is simple**: `/record-event/by-note-path` → `/enqueue-event/by-note-path`

5. **Method rename is straightforward**: `recordVisitEvent` → `enqueueVisitEvent`

### File Inventory

**Kotlin Files to Modify** (7):
1. `ServerInterfaceConstants.kt` - Update path constant
2. `VisitHistoryOperations.kt` - Change return type to Unit
3. `ControllerVisitHistory.kt` - Remove response creation, return Unit
4. `RecordVisitEventResponse.kt` - Can be deleted OR marked for future deletion
5. `RecordVisitEventStatus.kt` - Can be deleted OR marked for future deletion
6. `ControllerVisitHistoryIntegTest.kt` - Remove response assertions

**TypeScript Files to Modify** (6):
1. `ThorgServerClient.ts` - Change return type to Promise<void>
2. `ThorgServerClientImpl.ts` - Remove response handling
3. `RecordVisitEventResponse.ts` - Can be deleted OR marked for future deletion
4. `RecordVisitEventStatus.ts` - Can be deleted OR marked for future deletion
5. `ThorgClientProviderImpl.test.ts` - Remove response mocking
6. `FocusNoteChangeHandlerSendToServer.test.ts` - Update test expectations

**Bash Script to Modify** (1):
1. `thorg_record_visit_event.sh` - Update path in curl command

### Testing Strategy

**Kotlin Tests**:
- Update all tests in `ControllerVisitHistoryIntegTest.kt` to remove response assertions
- Tests should verify events are enqueued (check internal state if possible)
- May need to check visit history was recorded via separate query

**TypeScript Tests**:
- Update mocks to return void
- Remove response assertion code
- Verify error handling still works (catch block still needed)

**Integration Testing**:
- Run existing integration tests
- Verify visit history is still recorded correctly
- Check logs show events are being processed

### Decision: Response Types

**Options**:
1. **Delete immediately** - Clean removal
2. **Mark deprecated** - Gradual migration
3. **Leave unused** - Minimal change

**Recommendation**: Delete the response types as part of this refactoring since:
- No external consumers (VSCode extension is packaged with server)
- Clean change aligns with project principles (avoid @Deprecated)
- Response has no functional value
- This is the right time to clean up

### Risks & Mitigations

**Low Risk**:
- Return type change is compile-time checked
- All call sites already ignore response
- No backward compatibility needed

**Potential Issues**:
- Tests may be more complex without response to assert on
  - Mitigation: Assert on visit history records directly
- Debugging becomes slightly harder without immediate feedback
  - Mitigation: Logs still show what happened

### Build & Test Commands

**Kotlin**:
```bash
cd /usr/local/workplace/thorg-root/source/libraries/kotlin-mp/kotlin-jvm/thorgServer
./gradlew clean compileKotlin
./gradlew test
```

**TypeScript**:
```bash
cd /usr/local/workplace/thorg-root/source/app/thorg-vscode
./compile.sh
npm run test
```

## Implementation Phases

### Phase 1: Backend Changes
1. Update path constant
2. Change method signature to return Unit
3. Remove response creation logic
4. Update tests

### Phase 2: Frontend Changes
5. Update TypeScript client interface
6. Update TypeScript client implementation
7. Update tests
8. Update CLI script

### Phase 3: Cleanup
9. Delete response type files
10. Run full test suite
11. Verify compilation

## Notes

- The backend already has proper logging via `Out` interface
- Error cases are already logged appropriately
- No need to change internal enqueuing logic
- FileReloadEventEnqueuer logic should remain unchanged

---

## ITERATION 1: Addressing Reviewer Feedback

### Question 1: Should `recordVisitEventInternal()` be renamed?

**ANSWER**: YES, rename to `enqueueVisitEventInternal()` for consistency.

**Rationale**:
- This method calls `scheduleVisitEventForRecord()`, which enqueues the event
- "Enqueue" accurately describes the behavior (async, fire-and-forget)
- Consistency with the public API rename is important
- The method doesn't "record" immediately - it schedules for eventual recording

**Decision**: ACCEPT this feedback and update the plan.

---

### Question 2: What's the actual API for querying visit history in tests?

**ANSWER**: Visit history verification in tests uses direct file system checks.

**Investigation findings**:
From `ControllerVisitHistoryIntegTest.kt` (lines 211-246):
```kotlin
// Wait for visit history to be persisted
thorgKernel.awaitZeroOutstandingEventsNoMinDelay(timeout = 10.seconds)

// THEN: Visit history file should exist and contain the event
val visitHistoryFile = file(
  filePath(
    micronautTestWorkspace.workspace.path.absoluteNormalizedPathStr,
    ".thorg",
    "visit_history",
    "${testNote.id()}.jsonl",
  ),
)

withClue("Visit history file should exist") {
  visitHistoryFile.exists() shouldBe true
}

withClue("Visit history should contain FOCUS event") {
  val content = visitHistoryFile.readText()
  content shouldContain "FOCUS"
}
```

**Test strategy**:
1. Call `thorgKernel.awaitZeroOutstandingEventsNoMinDelay(timeout = 10.seconds)` to wait for async processing
2. Check visit history file at `.thorg/visit_history/{noteId}.jsonl`
3. Verify file exists and contains expected action (FOCUS/UNFOCUS)

**Alternative API** (from `VisitHistoryService.kt`):
- `getVisitEventFromCache(noteId: NoteId): VisitHistoryEvent?` - Could be used but may not reflect persisted state
- File-based verification is more robust for integration tests

**Decision**: Update plan to use the file-based verification approach seen in existing tests.

---

### Question 3: For error cases, should we verify that NO visit was recorded?

**ANSWER**: YES, for consistency and correctness.

**Investigation findings**:
From `ControllerVisitHistoryIntegTest.kt` (line 249):
```kotlin
@Test
fun recordVisitEventDoesNotRecordVisitHistoryWhenFileIsNotMarkdown() = runBlocking {
  // ... test that verifies NO visit history is recorded for NOT_MARKDOWN
}
```

**Current behavior**:
- The existing test suite already has a test (`recordVisitEventDoesNotRecordVisitHistoryWhenFileIsNotMarkdown`) that verifies NO visit is recorded for error cases
- This is important because error cases should not pollute visit history

**Decision**: ACCEPT this feedback. For error cases (NOT_MARKDOWN, NOT_IN_VAULT, PARSE_FAILED, FILE_NOT_FOUND), we should:
1. Wait for event processing
2. Verify the visit history file does NOT exist for that note
3. This ensures error cases don't create spurious visit records

---

### Question 4: Is the simplified TypeScript logging intentional?

**ANSWER**: YES, it's intentional and appropriate.

**Rationale**:
1. **Fire-and-forget pattern**: When we enqueue an event, we don't get server-side confirmation of what happened
2. **Log what we know**: We only know what we sent (notePath, action) - not what the server did with it
3. **Server logs the details**: The Kotlin side already logs comprehensive details:
   - `record_visit_event_previously_indexed` with file path and note ID
   - `record_visit_event_newly_indexed` with file path and note ID
   - `skip_record_visit_event_not_markdown`, `skip_record_visit_event_not_in_vault`, etc.
4. **Reduced coupling**: Client shouldn't depend on server response details for fire-and-forget operations

**Current logging**:
```typescript
// Before (with response):
this.out.debugNoWaiting(
  'recorded_visit_event',
  new Val(response.technicalDetails, ValType.RECORD_VISIT_EVENT_RESPONSE_TECHNICAL_DETAILS, 'technical_details')
);

// After (fire-and-forget):
this.out.debugNoWaiting(
  'enqueued_visit_event',
  new Val(request.notePath, ValType.FILE_PATH, 'note_path'),
  new Val(request.action, ValType.VISIT_ACTION, 'action')
);
```

**Decision**: REJECT this feedback as a concern. The simplified logging is correct and follows the fire-and-forget pattern. The plan is already correct on this point.

---

### Question 5: Where is `RECORD_VISIT_EVENT_RESPONSE_TECHNICAL_DETAILS` defined?

**ANSWER**: In `ValType.ts` at lines 132-135.

**Location**: `/usr/local/workplace/thorg-root/source/app/thorg-vscode/thorg-core-shared-ts/src/core/logging/data/ValType.ts`

**Code**:
```typescript
/** For technical details from RecordVisitEventResponse */
static RECORD_VISIT_EVENT_RESPONSE_TECHNICAL_DETAILS = new ValType(
  'RECORD_VISIT_EVENT_RESPONSE_TECHNICAL_DETAILS',
  UserSpecificity.USER_SPECIFIC
);
```

**Decision**: Add this specific file to the cleanup steps in Phase 4.

---

## Updated Decisions Based on Reviewer Feedback

1. ✅ **ACCEPT**: Rename `recordVisitEventInternal()` to `enqueueVisitEventInternal()`
2. ✅ **CLARIFIED**: Test verification uses file system checks with `awaitZeroOutstandingEventsNoMinDelay()`
3. ✅ **ACCEPT**: Verify NO visit was recorded for error cases
4. ❌ **REJECT AS CONCERN**: Simplified TypeScript logging is intentional and correct
5. ✅ **CLARIFIED**: `ValType.RECORD_VISIT_EVENT_RESPONSE_TECHNICAL_DETAILS` is in `ValType.ts` lines 132-135

## Next Steps

Update PUBLIC plan with:
1. Internal method rename (`recordVisitEventInternal` → `enqueueVisitEventInternal`)
2. Detailed test verification strategy using file-based checks
3. Negative assertions for error cases
4. Specific file path for ValType cleanup
5. Rationale for simplified TypeScript logging
