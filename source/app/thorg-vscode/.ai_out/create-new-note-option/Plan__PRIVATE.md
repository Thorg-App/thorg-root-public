# Create New Note Option - Private Implementation Context (Revised)

## Implementer Notes

### Key Files and Their Current State

**ThorgServerClientImpl.ts** (line 306-309):
```typescript
private async simpleSearchForRequest(request: { searchString: string; maxResultCount: number }) {
  return (await this.l0Client.postCallWithRequest<SearchResponse>(`note-previews/get/by-search`, request))
    .previews;
}
```
**Change**: Remove `.previews`, return full response directly.

**SearchResponse.ts** (full file):
```typescript
import { MatchedNotePreview } from './Note';

export interface SearchResponse {
  previews: MatchedNotePreview[];
}
```
**Change**: Add `isEligibleForNewNote: boolean`

**ThorgQuickPickItem** (current):
```typescript
export interface ThorgQuickPickItem extends vscode.QuickPickItem {
  matched: MatchedNotePreview;
  label: string;
}
```
**Change**: Make this a discriminated union with `kind` field, add type guards.

---

## Complete List of Callers to Update

### Direct Interface Changes
1. `thorg-core-shared-ts/src/core/thorgClient/ThorgLightClient.ts` (line 16)
2. `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` (line 21)
3. `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` (lines 161, 306)

### Callers That Access Return Value
4. `thorg-presentation/src/components/QuickSearchView/QuickSearchView.tsx` (line 73)
   - Returns value directly, must extract `.previews`
5. `thorg-presentation/src/storybookUtil/mock/MockThorgLightClient.ts` (line 103)
   - Mock implementation, return `{ previews: [...], isEligibleForNewNote: true }`
6. `src/vscode/search/quickSearch/QuickSearchProvider.ts` (lines 118, 131)
   - Main implementation, use new formatter method
7. `src/vscode/commands/search/quick/inHierarchy/QuickSearchInSubtreeBase.ts` (line 95)
   - Extract `.previews` (in-subtree doesn't show create option)
8. `src/vscode/commands/dev/sub/commands/ThorgServerTimingDevSubCommand.ts` (line 80)
   - Timing test, handle response type change

### Test Mocks
9. `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts` (line 16)
10. `thorg-core-ts/src/core/thorgClient/ThorgServerClient.integtest.ts` (line 90)
11. `thorg-core-ts/src/core/thorgClient/ThorgServerClient.shallowcheck.integtest.ts` (lines 32, 44, 79)

---

## Staleness Solution

In `showQuickSearchInputImpl`, the staleness check:

```typescript
quickPick.onDidChangeValue(async (query) => {
  const result = await searchFunction(query);
  
  // STALENESS CHECK
  if (result.searchQuery === quickPick.value) {
    quickPick.items = result.items;
  } else {
    // Log and discard stale results
  }
});
```

**Why this works**:
- `quickPick.value` always reflects the CURRENT input at check time
- `result.searchQuery` is captured when the API call was initiated
- If user types more while API is in flight, values will differ
- Example: User types "test", then "testing" quickly. If "test" results arrive after "testing" results, they're discarded.

---

## Wiring Chain for UserNotifierL0

```
Initializer
  ↓ creates
UserNotifierVSC (implements UserNotifierL0)
  ↓ passed to
ServerDependentCommandFactory (already has userNotifierL0)
  ↓ ADD: pass to
QuickSearchCommandFactory (ADD userNotifierL0 param)
  ↓ pass to
QuickSearchProvider (ADD userNotifierL0 param)
```

**Changes needed**:
1. `QuickSearchCommandFactory` - add `userNotifierL0: UserNotifierL0` to constructor
2. `ServerDependentCommandFactory` - pass `this.userNotifierL0` when creating `QuickSearchCommandFactory`
3. `QuickSearchProvider` - add `userNotifierL0: UserNotifierL0` to constructor

---

## Type Guards Pattern

```typescript
// In ThorgQuickPick.ts
export function isNoteItem(item: ThorgQuickPickItem): item is ThorgQuickPickNoteItem {
  return item.kind === 'note';
}

export function isCreateNewItem(item: ThorgQuickPickItem): item is ThorgQuickPickCreateNewItem {
  return item.kind === 'create-new';
}
```

**Usage in QuickSearchProvider**:
```typescript
// For logging (filter first, then map)
const noteItems = result.items.filter(isNoteItem);
noteItems.map((item) => item.matched.preview.name)

// For selection handling
if (isCreateNewItem(selected)) {
  // Handle create new
} else if (isNoteItem(selected)) {
  this.editorActions.openNoteInEditor(selected.matched);
}
```

---

## Important: Do NOT Create Legacy Interface

The original plan suggested keeping `ThorgQuickPickLegacyItem`. This has been removed.

Per CLAUDE.md: "Avoid @Deprecated" and "refactor directly". All code should be updated to use the new union types and type guards.

---

## Test Files to Update/Create

### New Tests Needed
1. `QuickPickFormatter.test.ts` - test new methods
2. `ThorgQuickPick.test.ts` (or add to existing) - test type guards

### Existing Tests to Update (mock return types)
1. `ThorgClientProviderImpl.test.ts`
2. `ThorgServerClient.integtest.ts`
3. `ThorgServerClient.shallowcheck.integtest.ts`

---

## Commands Not Changed

No new commands - this is purely a UI enhancement within existing quick search.
