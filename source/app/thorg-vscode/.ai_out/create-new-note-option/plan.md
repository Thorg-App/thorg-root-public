# Implementation Plan: Create New Note Option in Quick Search (Revised)

## Overview

Update the client to handle the new server response format with `isEligibleForNewNote` and show a "Create new note?" option in the quick search when appropriate.

## Requirements Summary

1. Update `SearchResponse` to include `isEligibleForNewNote`
2. Update `ThorgServerClientImpl.simpleSearchForRequest` to return full response
3. Update `QuickSearchProvider` to show "Create new note?" when eligible
4. Handle staleness - only show for current search string
5. Show info message on click (not implemented yet)

---

## Step-by-Step Implementation

### Step 1: Update SearchResponse Type

**File**: `thorg-core-shared-ts/src/core/thorgClient/data/SearchResponse.ts`

**Current**:
```typescript
import { MatchedNotePreview } from './Note';

export interface SearchResponse {
  previews: MatchedNotePreview[];
}
```

**Updated**:
```typescript
import { MatchedNotePreview } from './Note';

/**
 * Response from the server for note search operations.
 */
export interface SearchResponse {
  /** The matched note previews from the search */
  readonly previews: MatchedNotePreview[];
  
  /**
   * Whether the current search query is eligible for creating a new note.
   * When true, UI should offer user the option to create a new note with the search query.
   */
  readonly isEligibleForNewNote: boolean;
}
```

---

### Step 2: Update ThorgLightClient Interface

**File**: `thorg-core-shared-ts/src/core/thorgClient/ThorgLightClient.ts`

**Change**:
```typescript
// Before
searchNotes(searchNotesRequest: SearchNotesRequest): Promise<MatchedNotePreview[]>;

// After
searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse>;
```

**Note**: This is a breaking change. All callers must be updated (see Step 7).

---

### Step 3: Update ThorgServerClient Interface

**File**: `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts`

**Change**:
```typescript
// Before
searchNotes(searchNotesRequest: SearchNotesRequest): Promise<MatchedNotePreview[]>;

// After
searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse>;
```

---

### Step 4: Update ThorgServerClientImpl

**File**: `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts`

**Update simpleSearchForRequest** (lines 306-309):
```typescript
// Before
private async simpleSearchForRequest(request: { searchString: string; maxResultCount: number }) {
  return (await this.l0Client.postCallWithRequest<SearchResponse>(`note-previews/get/by-search`, request))
    .previews;
}

// After
private async simpleSearchForRequest(request: { searchString: string; maxResultCount: number }): Promise<SearchResponse> {
  return await this.l0Client.postCallWithRequest<SearchResponse>(`note-previews/get/by-search`, request);
}
```

**Update searchNotes** (lines 161-168):
```typescript
// Before
async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<MatchedNotePreview[]> {
  let request: any = {
    maxResultCount: ThorgCoreSharedConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS,
    ...searchNotesRequest,
  };
  return await this.simpleSearchForRequest(request);
}

// After
async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse> {
  let request: any = {
    maxResultCount: ThorgCoreSharedConstants.QUICK_SEARCH_DEFAULT_MAX_RESULTS,
    ...searchNotesRequest,
  };
  return await this.simpleSearchForRequest(request);
}
```

---

### Step 5: Create QuickSearchItem Union Type with Type Guard

**File**: `src/vscode/userIO/inputFromUser/quickPick/ThorgQuickPick.ts`

Add discriminated union types and type guard:

```typescript
import * as vscode from 'vscode';
import { QuickPick } from 'vscode';
import { MatchedNotePreview } from 'thorg-core-shared-ts';

/** Regular search result item */
export interface ThorgQuickPickNoteItem extends vscode.QuickPickItem {
  readonly kind: 'note';
  readonly matched: MatchedNotePreview;
  label: string;
}

/** Special item for creating a new note */
export interface ThorgQuickPickCreateNewItem extends vscode.QuickPickItem {
  readonly kind: 'create-new';
  readonly searchQuery: string;
  label: string;
}

/** Union of all quick pick item types */
export type ThorgQuickPickItem = ThorgQuickPickNoteItem | ThorgQuickPickCreateNewItem;

/**
 * Type guard to check if a quick pick item is a note item.
 * Use this for type-safe access to the `matched` property.
 */
export function isNoteItem(item: ThorgQuickPickItem): item is ThorgQuickPickNoteItem {
  return item.kind === 'note';
}

/**
 * Type guard to check if a quick pick item is a create-new item.
 */
export function isCreateNewItem(item: ThorgQuickPickItem): item is ThorgQuickPickCreateNewItem {
  return item.kind === 'create-new';
}

// ... rest of ThorgQuickPick and ThorgQuickPickFactory remain the same
```

---

### Step 6: Update QuickPickFormatter

**File**: `src/vscode/userIO/inputFromUser/quickPick/QuickPickFormatter.ts`

Add new methods for formatting with create-new option:

```typescript
/**
 * Creates a "Create new note" quick pick item.
 * @param searchQuery The search query that will become the new note name
 */
public createNewNoteItem(searchQuery: string): ThorgQuickPickCreateNewItem {
  return {
    kind: 'create-new',
    label: '$(add) Create new note',
    description: `"${searchQuery}"`,
    detail: 'Create a new note with this name',
    searchQuery: searchQuery,
    alwaysShow: true,
  };
}

/**
 * Formats search results for quick search, optionally adding a "Create new note" option.
 */
public formatResultsForQuickSearchWithCreateOption(
  realResults: MatchedNotePreview[],
  isEligibleForNewNote: boolean,
  searchQuery: string
): ThorgQuickPickItem[] {
  const noteItems: ThorgQuickPickNoteItem[] = realResults.map((matched: MatchedNotePreview) => ({
    kind: 'note' as const,
    label: this.formatMainLabel(matched),
    description: this.formatDescription(matched),
    detail: this.formatDetail(matched),
    noteFilePath: this.getFilePath(matched),
    matched: matched,
    alwaysShow: true,
  }));

  if (isEligibleForNewNote) {
    return [...noteItems, this.createNewNoteItem(searchQuery)];
  }

  return noteItems;
}
```

---

### Step 7: Update All searchNotes Callers (Breaking Change Updates)

This is the critical step - all callers of `searchNotes` must be updated.

#### 7.1 QuickSearchView.tsx

**File**: `thorg-presentation/src/components/QuickSearchView/QuickSearchView.tsx`

```typescript
// Before (line 67-77)
const handleQuerySubmit = async (query: string): Promise<MatchedNotePreview[]> => {
  return thorgLightClient.searchNotes({
    searchString: query,
    maxResultCount: maxResults,
    noteNameTruncationMaxLength: 50,
  });
};

// After
const handleQuerySubmit = async (query: string): Promise<MatchedNotePreview[]> => {
  const response = await thorgLightClient.searchNotes({
    searchString: query,
    maxResultCount: maxResults,
    noteNameTruncationMaxLength: 50,
  });
  return response.previews;
};
```

#### 7.2 MockThorgLightClient.ts

**File**: `thorg-presentation/src/storybookUtil/mock/MockThorgLightClient.ts`

```typescript
// Before (line 103)
public async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<MatchedNotePreview[]> {
  // ... implementation
  return results;
}

// After
public async searchNotes(searchNotesRequest: SearchNotesRequest): Promise<SearchResponse> {
  // ... implementation
  return {
    previews: results,
    isEligibleForNewNote: true, // Mock always allows creating new notes
  };
}
```

#### 7.3 QuickSearchInSubtreeBase.ts

**File**: `src/vscode/commands/search/quick/inHierarchy/QuickSearchInSubtreeBase.ts`

```typescript
// Before (line 94-95)
return this.quickPickFormatter.formatResultsForQuickSearch(
  await (await this.getThorgClient()).searchNotes(searchParams)
);

// After
const response = await (await this.getThorgClient()).searchNotes(searchParams);
return this.quickPickFormatter.formatResultsForQuickSearch(response.previews);
```

**Note**: `QuickSearchInSubtreeBase` does NOT need the "create new" option since it's searching within a subtree. Just extract `.previews`.

#### 7.4 ThorgServerTimingDevSubCommand.ts

**File**: `src/vscode/commands/dev/sub/commands/ThorgServerTimingDevSubCommand.ts`

```typescript
// Line 80 - timing test, just needs result extraction if checking length
const response = await client.searchNotes(searchRequest);
// If the result is used, access response.previews
```

#### 7.5 Test Files

**ThorgClientProviderImpl.test.ts** (line 16):
```typescript
// Before
searchNotes: async () => [],

// After
searchNotes: async () => ({ previews: [], isEligibleForNewNote: false }),
```

**ThorgServerClient.integtest.ts** (line 90):
```typescript
// Before
let response = await client.searchNotes(request);

// After - response is now SearchResponse, access .previews if checking results
let response = await client.searchNotes(request);
// Use response.previews for the actual notes
```

**ThorgServerClient.shallowcheck.integtest.ts** (lines 32, 44, 79):
```typescript
// Similar updates - response is now SearchResponse
const searchResponse = await client.searchNotes(searchRequest);
// Access searchResponse.previews for the actual notes
```

---

### Step 8: Update QuickSearchProvider with Staleness Handling

**File**: `src/vscode/search/quickSearch/QuickSearchProvider.ts`

**Add UserNotifierL0 dependency to constructor**:
```typescript
constructor(
  private readonly versionProvider: VersionProvider,
  private readonly thorgClientProvider: ThorgClientProvider,
  private readonly errorProcessor: ErrorProcessor,
  private readonly editorActions: EditorActions,
  private readonly editorState: EditorState,
  private readonly quickPickFormatter: QuickPickFormatter,
  private readonly configManager: ConfigManagerL1,
  private readonly userMessageFactory: UserMessageFactory,
  private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
  private readonly tabCompletionHandler: QuickSearchTabCompletionHandler,
  private readonly userNotifierL0: UserNotifierL0,  // ADD THIS
  private readonly outFactory: OutFactory
) {
  this.out = outFactory.getOutForClass('QuickSearchProvider');
}
```

**Update SearchFunction type and add SearchFunctionResult**:
```typescript
/** Result of search function including metadata for staleness detection */
interface SearchFunctionResult {
  readonly items: ThorgQuickPickItem[];
  readonly searchQuery: string;  // The query this result was for
}

type SearchFunction = (query: string) => Promise<SearchFunctionResult>;
```

**Update showQuickSearchInputImpl**:
```typescript
async showQuickSearchInputImpl(searchFunction: SearchFunction, placeholder: string) {
  const quickPick = ThorgQuickPickFactory.create();
  quickPick.placeholder = placeholder;

  await QuickSearchTabCompletionSession.start(quickPick, this.tabCompletionHandler, this.outFactory);

  quickPick.onDidChangeValue(async (query) => {
    if (query.length === 0) {
      quickPick.items = [];
      return;
    }

    quickPick.busy = true;

    try {
      const result = await searchFunction(query);

      // STALENESS CHECK: Only apply results if the query matches current value
      // This prevents stale results from overwriting newer search results.
      // Race condition example: User types "test", then "testing" quickly.
      // If "test" results arrive after "testing" results, we discard them.
      if (result.searchQuery === quickPick.value) {
        quickPick.items = result.items;

        // Filter to note items for logging (create-new items don't have matched)
        const noteItems = result.items.filter(isNoteItem);
        if (noteItems.length > 0) {
          this.out.infoNoWaiting(
            'note_names_set_in_quick_pick',
            new Val(
              noteItems.map((item) => item.matched.preview.name),
              ValType.ARR_USER_SPECIFIC
            ),
            new Val(quickPick.items.length, ValType.COUNT, 'number_of_items_in_quick_pick')
          );
        }
      } else {
        this.out.debugNoWaiting(
          'discarding_stale_search_results',
          new Val(result.searchQuery, ValType.STRING, 'result_query'),
          new Val(quickPick.value, ValType.STRING, 'current_query')
        );
      }
    } catch (error) {
      this.errorProcessor.processDecoratedError({
        userFacingMessageTitle: 'Search failed',
        logMessage: 'search_failed',
        error: error,
      });
    } finally {
      quickPick.busy = false;
    }
  });

  quickPick.onDidAccept(() => {
    const selected = quickPick.selectedItems[0];

    if (selected) {
      if (isCreateNewItem(selected)) {
        // Show not implemented message
        this.userNotifierL0.showInfoMessageRaw(
          `Create new note feature is coming soon. You searched for: "${selected.searchQuery}"`
        );
      } else if (isNoteItem(selected)) {
        this.editorActions.openNoteInEditor(selected.matched);
      }
    }

    quickPick.hide();
  });

  quickPick.show();
}
```

**Update performQuickSearch**:
```typescript
private async performQuickSearch(query: string): Promise<SearchFunctionResult> {
  const client = await this.thorgClientProvider.getClient();

  const response = await client.searchNotes({
    searchString: query,
    noteNameTruncationMaxLength: await this.getMaxLengthForQuickPickLabel(),
  });

  const items = this.quickPickFormatter.formatResultsForQuickSearchWithCreateOption(
    response.previews,
    response.isEligibleForNewNote,
    query
  );

  return { items, searchQuery: query };
}
```

**Update performQuickSearchWithPredefinedSinceFilter**:
```typescript
private async performQuickSearchWithPredefinedSinceFilter(
  query: string,
  commandData: SinceTimeFilterCommandData
): Promise<SearchFunctionResult> {
  const client = await this.thorgClientProvider.getClient();

  const response = await client.searchNotes({
    searchString: query,
    noteNameTruncationMaxLength: await this.getMaxLengthForQuickPickLabel(),
    ...commandData.dateFilter,
  });

  const items = this.quickPickFormatter.formatResultsForQuickSearchWithCreateOption(
    response.previews,
    response.isEligibleForNewNote,
    query
  );

  return { items, searchQuery: query };
}
```

---

### Step 9: Wire UserNotifierL0 Through the Factory Chain

#### 9.1 Update QuickSearchCommandFactory

**File**: `src/vscode/startup/commandFactory/serverDependent/QuickSearchCommandFactory.ts`

Add `userNotifierL0` to constructor:

```typescript
constructor(
  private readonly outFactory: OutFactory,
  private readonly errorProcessor: ErrorProcessor,
  private readonly editorState: EditorState,
  private readonly versionProvider: VersionProvider,
  private readonly quickPickFormatter: QuickPickFormatter,
  private readonly editorActions: EditorActions,
  private readonly configManagerL1: ConfigManagerL1,
  private readonly thorgClientProvider: ThorgClientProvider,
  private readonly userMessageFactory: UserMessageFactory,
  private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil,
  private readonly commandIdFactory: CommandIdFactory,
  private readonly quickSearchTabCompletionHandler: QuickSearchTabCompletionHandler,
  private readonly userNotifierL0: UserNotifierL0  // ADD THIS
) {
  this.searchProvider = new QuickSearchProvider(
    this.versionProvider,
    this.thorgClientProvider,
    this.errorProcessor,
    this.editorActions,
    this.editorState,
    this.quickPickFormatter,
    this.configManagerL1,
    this.userMessageFactory,
    this.predefinedTimeFilterStringUtil,
    this.quickSearchTabCompletionHandler,
    this.userNotifierL0,  // ADD THIS
    this.outFactory
  );
}
```

#### 9.2 Update ServerDependentCommandFactory

**File**: `src/vscode/startup/commandFactory/ServerDependentCommandFactory.ts`

Pass `userNotifierL0` when creating `QuickSearchCommandFactory`:

```typescript
this.quickSearchCommandFactory = new QuickSearchCommandFactory(
  this.outFactory,
  this.errorProcessor,
  this.editorState,
  this.versionProvider,
  this.quickPickFormatter,
  this.editorActions,
  this.configurationManager,
  this.thorgClientProvider,
  this.userMessageFactory,
  this.predefinedTimeFilterStringUtil,
  this.commandIdFactory,
  this.quickSearchTabCompletionHandler,
  this.userNotifierL0  // ADD THIS - already available in constructor
);
```

---

## File Changes Summary

| File | Action | Description |
|------|--------|-------------|
| `thorg-core-shared-ts/.../data/SearchResponse.ts` | MODIFY | Add `isEligibleForNewNote` field |
| `thorg-core-shared-ts/.../ThorgLightClient.ts` | MODIFY | Update `searchNotes` return type |
| `thorg-core-shared-ts/.../ThorgServerClient.ts` | MODIFY | Update `searchNotes` return type |
| `thorg-core-shared-ts/.../impl/ThorgServerClientImpl.ts` | MODIFY | Return full response |
| `thorg-presentation/.../QuickSearchView.tsx` | MODIFY | Extract `.previews` from response |
| `thorg-presentation/.../MockThorgLightClient.ts` | MODIFY | Return `SearchResponse` |
| `src/.../quickPick/ThorgQuickPick.ts` | MODIFY | Add union types + type guards |
| `src/.../quickPick/QuickPickFormatter.ts` | MODIFY | Add format methods |
| `src/.../QuickSearchProvider.ts` | MODIFY | Staleness + create option + UserNotifierL0 |
| `src/.../QuickSearchInSubtreeBase.ts` | MODIFY | Extract `.previews` from response |
| `src/.../ThorgServerTimingDevSubCommand.ts` | MODIFY | Handle new response type |
| `src/.../QuickSearchCommandFactory.ts` | MODIFY | Add userNotifierL0 param |
| `src/.../ServerDependentCommandFactory.ts` | MODIFY | Pass userNotifierL0 |
| Test files (3 files) | MODIFY | Update mock return types |

---

## Testing Strategy

### Unit Tests

1. **QuickPickFormatter.test.ts**:
   - Test `createNewNoteItem` creates correct item structure
   - Test `formatResultsForQuickSearchWithCreateOption` adds create item when eligible
   - Test `formatResultsForQuickSearchWithCreateOption` does NOT add create item when not eligible

2. **ThorgQuickPick.test.ts** (or add to existing):
   - Test `isNoteItem` type guard returns true for note items
   - Test `isNoteItem` type guard returns false for create-new items
   - Test `isCreateNewItem` type guard works correctly

### Integration Tests (Recommended)

1. **End-to-end search with create option**:
   - Start server
   - Search for a term that should show create option
   - Verify "Create new note" appears in results
   - Verify clicking it shows the info message

2. **Staleness test**:
   - Mock slow API response
   - Trigger search, then quickly change query
   - Verify stale results are discarded

---

## Potential Risks and Mitigations

1. **Breaking Change**: `searchNotes` return type changes from `MatchedNotePreview[]` to `SearchResponse`
   - **Mitigation**: All callers documented and update instructions provided

2. **Type Safety in Quick Pick**: TypeScript union types require proper narrowing
   - **Mitigation**: Type guards provided and used consistently

3. **Race Conditions**: Multiple concurrent searches
   - **Mitigation**: Simple string comparison in staleness check handles all cases

---

## Dependencies

- No new npm packages needed
- All changes are internal to the codebase
