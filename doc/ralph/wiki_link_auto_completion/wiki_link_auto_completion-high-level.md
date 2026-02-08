# Wiki Link Auto-Completion

## Problem Statement
Users need efficient wiki-link completion when typing `[[` in VSCode. Currently there's no auto-completion support, forcing users to remember exact note names or manually search. This feature provides recency-prioritized suggestions that surface recently visited notes first.

## Goals
- Enable CTRL+space triggered auto-completion for wiki links (`[[query`)
- Prioritize recently visited/modified notes in completion results
- Provide reusable search infrastructure for future use cases (not just auto-complete)

## Non-Goals (Out of Scope)
- Inline/as-you-type completion (only CTRL+space triggered)
- Completion for other link types (only wiki links `[[...]]`)
- Custom sorting preferences per user
- Completion inside code blocks or frontmatter

## Solution Overview
A two-tier priority search system runs 14 parallel queries (7 name-lookup + 7 full-search), each with different time filters. Results are merged by priority order, deduplicated by note name, and limited to 20 items. The search logic lives in a reusable `AutoCompletionSearcher` component, with a thin API layer exposing it to VSCode.

## User-Facing Behavior

- **Behavior: Basic Completion**
  - GIVEN user is editing a markdown file in VSCode
  - WHEN user types `[[aut` and presses CTRL+space
  - THEN auto-completion dropdown shows matching notes (max 20)
  - AND notes matching by name appear before notes matching by content
  - AND recently visited notes appear before older notes within each tier

- **Behavior: Empty Query**
  - GIVEN user is editing a markdown file in VSCode
  - WHEN user types `[[` and presses CTRL+space (empty query)
  - THEN auto-completion dropdown shows recently visited notes

- **Behavior: Selection**
  - GIVEN auto-completion dropdown is showing results
  - WHEN user selects a completion item
  - THEN the wiki link is completed with the note name (e.g., `[[auto-archive-certain-notes]]`)

- **Behavior: Cross-Vault**
  - GIVEN multiple vaults are registered
  - WHEN user triggers auto-completion
  - THEN results include notes from ALL registered vaults
  - AND each result shows its vault name for disambiguation

- **Error: No Results**
  - GIVEN user is editing a markdown file
  - WHEN user triggers auto-completion with a query that matches nothing
  - THEN auto-completion dropdown shows empty list (no error)

## Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Trigger mechanism | CTRL+space only | Simpler implementation, avoids performance issues with keystroke-triggered searches |
| Deduplication key | Note name | Wiki links use note names; prevents duplicates from appearing when same note matches multiple queries |
| Max results | 20 per query, 20 total | Balance between UX and performance |
| Search scope | All registered vaults | Users expect to link to any note regardless of current file location |
| Priority structure | Ordered query list | Makes it trivial to reorder priorities by moving queries in the list |
| Name lookup method | New `lookupNoteNameOnly` | Keeps SearchIndex methods simple and focused |

## Key Types & Interfaces

| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `WikiLinkAutoCompletionRequest` | API request from TS | thorgCoreShared | `query: String` |
| `WikiLinkAutoCompletionResponse` | API response to TS | thorgCoreShared | `items: List<WikiLinkCompletionItem>` |
| `WikiLinkCompletionItem` | Single completion result | thorgCoreShared | `noteName`, `noteId`, `noteTitle`, `vaultName`, `vaultPath` |
| `AutoCompletionSearcher` | Reusable search orchestration | thorgCore | `search(query): List<CompletionResult>` |

## Components / Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│ VSCode Extension (TypeScript)                                        │
│  └── WikiLinkCompletionProvider                                      │
│       └── WikiLinkAutoCompletionClient (calls server API)            │
└─────────────────────────────────────────────────────────────────────┘
                              │ HTTP POST
                              ▼
┌─────────────────────────────────────────────────────────────────────┐
│ thorg-server (Kotlin)                                                │
│  └── MarkdownEditorAutoCompleteController                            │
│       └── ThorgMarkdownEditorModel.getWikiLinkCompletions()          │
│            └── AutoCompletionSearcher.search()                       │
│                 ├── SearchIndex.lookupNoteNameOnly() × 7 (parallel)  │
│                 └── SearchIndex.search() × 7 (parallel)              │
└─────────────────────────────────────────────────────────────────────┘
```

**AutoCompletionSearcher Algorithm:**

```
Tier 1 (Name Lookup - fuzzy match on note name only):
  Query 1: lookupNoteNameOnly + visited: today
  Query 2: lookupNoteNameOnly + visited: yesterday
  Query 3: lookupNoteNameOnly + visited: week
  Query 4: lookupNoteNameOnly + visited: month
  Query 5: lookupNoteNameOnly + modified: month   ← Note: modified, not visited
  Query 6: lookupNoteNameOnly + visited: year
  Query 7: lookupNoteNameOnly + all

Tier 2 (Full Search - matches content too):
  Query 8:  search + visited: today
  Query 9:  search + visited: yesterday
  Query 10: search + visited: week
  Query 11: search + visited: month
  Query 12: search + modified: month              ← Note: modified, not visited
  Query 13: search + visited: year
  Query 14: search + all

All 14 queries run in parallel.
Results merged in order (Query 1 → Query 14).
Deduplicate by note name (keep first occurrence).
Return top 20 (configurable)
```

## Success Criteria
- [x] CTRL+space in `[[query` position triggers completion with relevant results
- [x] Recently visited notes appear before older notes
- [x] Name matches appear before content-only matches
- [x] Results show vault info for disambiguation
- [x] Empty query returns recently visited notes
- [ ] Response time < 500ms for typical queries (pending performance testing)

## Phases Overview

| Phase | Name | Summary |
|-------|------|---------|
| 01 | search_infrastructure | Add `lookupNoteNameOnly` to SearchIndex + create `AutoCompletionSearcher` |
| 02 | api_and_controller | Define API types, add model method, create controller, wire into kernel |
| 03 | vscode_integration | TypeScript client + VSCode completion provider |

See individual task files in `./tasks/done/` for details.

## Open Questions (if any)
- None at this time
