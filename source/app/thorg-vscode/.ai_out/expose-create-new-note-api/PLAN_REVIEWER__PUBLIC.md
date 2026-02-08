# Plan Review: Expose createNewNote API

## Summary

The plan follows the established pattern from `getVaultChoicesForNoteCreation` and is generally well-structured. However, there are a few issues that need attention.

## Review Findings

### BLOCKING Issues

#### 1. Incorrect Response Type File Location (Step 5)
**Issue**: The plan places `ThorgServerClientImpl.ts` in `thorg-core-shared-ts`, but the actual implementation is in:
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

The plan already correctly identifies this file, so this is just a minor path inconsistency in the summary table vs Step 5.

**Resolution**: No change needed - the file path in Step 5 is already correct.

#### 2. `NoteApiReply` Type Mismatch - Reuse Existing `Note` Type
**Issue**: The plan proposes creating a new `NoteApiReply.ts` type, but there's already an existing `Note` interface in:
- `thorg-core-shared-ts/src/core/thorgClient/data/Note.ts`

The existing `Note` interface already mirrors the Kotlin `NoteApiReply` structure (as documented in the file: "Mirror of Server note API reply").

**Resolution**:
- **Do NOT create a new `NoteApiReply.ts` file**
- Reuse the existing `Note` type from `Note.ts`
- `CreateNoteApiReply` should be:
  ```typescript
  import { Note } from './Note';

  export interface CreateNoteApiReply {
    note: Note;
  }
  ```

This adheres to the **DRY principle**.

### SUGGESTIONS

#### 1. Minor Field Alignment Check
The existing `Note` interface in TypeScript has these fields:
```typescript
export interface Note extends NoteNameTruncationReplyAddOn {
  id: string;
  vault: string;
  name: string;
  md: string;
  description: string | null;
  title: string;
  anchorPoint: string | null;
}
```

The Kotlin `NoteApiReply` has additional fields:
- `isStub: Boolean`
- `context: ContextApiReply?`

**Suggestion**: If these fields are needed for the `createNewNote` response, they should be added to the existing `Note` type (or handled as optional). However, for the initial implementation, using the existing `Note` type is acceptable - the server will return the superset, and TypeScript will just ignore the extra fields.

#### 2. Integration Test Location
The plan correctly identifies the test location in `thorg-core-ts/src/core/thorgClient/`. Good adherence to the existing pattern.

#### 3. Error Handling
**Suggestion**: Consider what happens if note creation fails (e.g., duplicate note name, invalid vault path). The test should include a negative test case. However, this can be added as a follow-up task.

## Files Review Summary

| Proposed Action | File | Verdict |
|-----------------|------|---------|
| CREATE | `data/CreateNoteApiRequest.ts` | OK |
| CREATE | `data/NoteApiReply.ts` | **REMOVE - use existing `Note` type** |
| CREATE | `data/CreateNoteApiReply.ts` | OK - but import `Note` instead of `NoteApiReply` |
| MODIFY | `data/index.ts` | OK - only add `CreateNoteApiRequest` and `CreateNoteApiReply` exports |
| MODIFY | `ThorgServerClient.ts` | OK |
| MODIFY | `impl/ThorgServerClientImpl.ts` | OK |
| CREATE | Integration test | OK |

## Decision

**REQUEST_CHANGES**

The plan needs one modification:
1. Use the existing `Note` type instead of creating a new `NoteApiReply` type

Once this change is made, the plan will be ready for implementation.
