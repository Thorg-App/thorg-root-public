# CLARIFIER Public Summary: new-note-operations

## Status
**NEEDS HUMAN CLARIFICATION** - No technical blockers found, but need design decisions.

## Task Overview
Create `getVaultChoicesForNoteCreation` operation in NewNoteOperations controller following VisitHistoryOperations pattern.

## What's Clear
- Backend logic exists: `kernel.internalObjects().newNoteLogic.getVaultChoicesForNoteCreation()`
- Pattern is well-established (VisitHistoryOperations as reference)
- File locations are clear
- No technical dependencies missing

## Questions for HUMAN

### 1. HTTP Method
Should we use GET (semantically correct for queries) or POST (matches existing @Body pattern)?

### 2. Response Type
Should we create a new `VaultApiReply` with minimal fields, or reuse existing `Vault` type?
Note: `Vault` includes file system paths (Directory, File) which may be too much for API layer.

### 3. URL Path
Suggested: `/new-note/vault-choices` - Does this match your conventions?

### 4. Request Object Name
Suggested: `NewNoteVaultChoicesApiRequest` - Acceptable?

## Recommendation
All questions are design/convention choices, not technical issues. Once clarified, implementation is straightforward.

## Next Step
After clarification: Proceed to DETAILED_PLANNING phase.
