# Create New Note Option - Public Context (Revised)

## Feature Summary
Add a "Create new note?" option to quick search results when the server indicates the search query is eligible for new note creation.

## Architecture Changes

### Data Flow
```
Server Response → SearchResponse (with isEligibleForNewNote) 
               → ThorgServerClientImpl (returns SearchResponse directly)
               → QuickSearchProvider (formats with QuickPickFormatter)
               → ThorgQuickPick (displays union type items)
               → User Selection → UserNotifierL0 (shows info message)
```

### Key Design Decisions

1. **Single Response Type**: Use `SearchResponse` directly (no separate client-level wrapper)
2. **Discriminated Union for Quick Pick Items**: Use `kind: 'note' | 'create-new'` to distinguish item types
3. **Type Guards**: Provide `isNoteItem` and `isCreateNewItem` for safe type narrowing
4. **Staleness Handling**: Compare search query at API call time with current quick pick value
5. **Dependency Injection**: Wire `UserNotifierL0` through factory chain

## Files Changed

### Core Shared TS Layer
- `SearchResponse.ts` - Add `isEligibleForNewNote` field
- `ThorgLightClient.ts` - Update interface return type to `SearchResponse`
- `ThorgServerClient.ts` - Update interface return type to `SearchResponse`
- `ThorgServerClientImpl.ts` - Return full response object

### Presentation Layer (Breaking Change Callers)
- `QuickSearchView.tsx` - Extract `.previews` from response
- `MockThorgLightClient.ts` - Return `SearchResponse`

### VSCode Layer
- `ThorgQuickPick.ts` - Add union types + type guards
- `QuickPickFormatter.ts` - Add create option formatting
- `QuickSearchProvider.ts` - Staleness check + create item handling + UserNotifierL0
- `QuickSearchInSubtreeBase.ts` - Extract `.previews` from response
- `QuickSearchCommandFactory.ts` - Add userNotifierL0 dependency
- `ServerDependentCommandFactory.ts` - Pass userNotifierL0

### Test Files
- `ThorgClientProviderImpl.test.ts` - Update mock
- `ThorgServerClient.integtest.ts` - Handle new response type
- `ThorgServerClient.shallowcheck.integtest.ts` - Handle new response type

## Breaking Change Impact

The `searchNotes` method return type changes from `MatchedNotePreview[]` to `SearchResponse`. All callers must be updated to access `.previews` for the actual note results.

## Testing Required
- Unit tests for QuickPickFormatter new methods
- Unit tests for type guards
- Integration tests for staleness handling
- Manual test for click behavior
