# Revised Implementation Plan: Expose createNewNote API

## Overview
Expose the `createNewNote` API from the TypeScript client. The Kotlin backend API is already implemented at `POST /note-creation/create-note`.

## Key Change from Original Plan
**BLOCKING Issue Resolved**: Reuse the existing `Note` type from `Note.ts` instead of creating a duplicate `NoteApiReply` type (DRY principle).

## Implementation Steps

### Step 1: Create Request Type
**File**: `thorg-core-shared-ts/src/core/thorgClient/data/CreateNoteApiRequest.ts`
```typescript
export interface CreateNoteApiRequest {
  noteName: string;   // Note name with .md extension
  vaultPath: string;  // Absolute path to the vault
}
```

### Step 2: Create Response Type (reuses existing Note)
**File**: `thorg-core-shared-ts/src/core/thorgClient/data/CreateNoteApiReply.ts`
```typescript
import { Note } from './Note';

export interface CreateNoteApiReply {
  note: Note;  // Reuses existing Note type
}
```

### Step 3: Export New Types
**File**: `thorg-core-shared-ts/src/core/thorgClient/data/index.ts`
```typescript
export * from './CreateNoteApiRequest';
export * from './CreateNoteApiReply';
```

### Step 4: Add Interface Method
**File**: `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`
```typescript
createNewNote(request: CreateNoteApiRequest): Promise<CreateNoteApiReply>;
```

### Step 5: Implement Method
**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`
```typescript
async createNewNote(request: CreateNoteApiRequest): Promise<CreateNoteApiReply> {
  return await this.l0Client.postCallWithRequest<CreateNoteApiReply>(
    'note-creation/create-note',
    request
  );
}
```

### Step 6: Create Integration Test
**File**: `thorg-core-ts/src/core/thorgClient/ThorgServerClient.createNewNote.integtest.ts`

GIVEN/WHEN/THEN style tests verifying note creation.

## Files Summary

| Action | File |
|--------|------|
| CREATE | `data/CreateNoteApiRequest.ts` |
| CREATE | `data/CreateNoteApiReply.ts` |
| MODIFY | `data/index.ts` |
| MODIFY | `ThorgServerClient.ts` |
| MODIFY | `impl/ThorgServerClientImpl.ts` |
| CREATE | Integration test |

## Validation
1. Run `./compile.sh`
2. Run `npm run test:core`
3. Run integration test

## Status: READY
