# Plan Reviewer - Private Context

## Review Status
- Round 1: NEEDS REVISION (2 blockers, 5 should-fix items)
- Round 2: APPROVED WITH MINOR REVISIONS (all blockers resolved, 1 minor inconsistency)
- Final verdict delivered: 2026-01-27

## Files Read During Review (Cumulative)
- `src/types/wiki-link.ts` - Confirmed `vaultName` is commented out, return types are `T | null`
- `src/dev/DevWikiResolver.ts` - Confirmed `DEV_NOTES` structure, no `vaultName`, returns `T | null`
- `src/dev/DevWikiResolver.test.ts` - Verified existing test patterns, data-driven tests
- `src/plugins/wiki-link/WikiLinkView.tsx` - Verified state machine, click handler
- `src/plugins/wiki-link/WikiLinkView.test.tsx` - Node environment tests, logic-focused (not DOM rendering)
- `src/plugins/standard-transclusion/StandardTransclusionView.tsx` - Verified sequential metadata->loop-check->content pipeline
- `src/plugins/standard-transclusion/loopDetection.ts` - Pure function, per-noteId, takes `ancestorPath` and `noteId`
- `src/plugins/standard-transclusion/loopDetection.test.ts` - Comprehensive tests
- `src/plugins/standard-transclusion/NestedMilkdownEditor.tsx` - Takes single content+noteId
- `src/plugins/standard-transclusion/TransclusionErrorBoundary.tsx` - Simple class component error boundary
- `src/context/WikiLinkContext.tsx` - Context provider with ancestorPath logic
- `src/components/ThorgMarkdownEditor.tsx` - Top-level component, passes resolver/onWikiLinkClick
- `src/dev/DevBootstrapApp.tsx` - Dev harness with handleWikiLinkClick navigating by DEV_NOTES lookup
- `src/types/index.ts` - Barrel exports
- CSS files: wikiLink.css, standardTransclusion.css, editor-variables.css

## Round 1 Issues Tracking

| Issue | Severity | Status |
|-------|----------|--------|
| MUST_FIX 1: Parallel arrays | Blocker | RESOLVED - TabNote discriminated union |
| MUST_FIX 2: Metadata/content alignment | Blocker | RESOLVED - getTransclusionContent bundles both |
| SHOULD_FIX 1: Two DEV_NOTES maps | Major | RESOLVED - Single Record<string, DevNote[]> |
| SHOULD_FIX 2: Missing StandardTransclusionView tests | Major | RESOLVED - buildTabNotes pure function + 6 test cases |
| SHOULD_FIX 3: handleHeaderClick multi-note | Major | RESOLVED - passes selectedNoteId from activeTabIndex |
| SHOULD_FIX 4: Playwright vs Vitest scope | Major | RESOLVED - Clarified manual Playwright during dev, formal tests follow-up |
| NICE_TO_HAVE 1: selectedNoteId naming | Minor | REJECTED by planner (acceptable) |
| NICE_TO_HAVE 2: activeTabIndex reset | Minor | NOTED, comment planned |
| NICE_TO_HAVE 3: aria-label on badge | Minor | INCORPORATED |
| NICE_TO_HAVE 4: All-notes-loop elimination | Minor | INCORPORATED via TabNote union |

## Round 2 New Issues

| Issue | Severity | Status |
|-------|----------|--------|
| Stale `loopDetected` in TransclusionState | Minor | Flagged for implementer to clean up during Phase 4 |
| NoteContent.vaultName redundancy | Observation | No action needed |

## Key Decisions Confirmed (Carried Forward)
1. onWikiLinkClick: Option A - `selectedNoteId?: string` on `WikiLinkTarget`
2. Tab Order: Resolver return order (first = first tab, active by default)
3. vaultName: Always required - resolved notes always have vault context
4. No external consumers of WikiLinkResolver -- API changes safe
5. CSS Variables phase removed -- reuse existing variables
6. WikiLinkNoteSelector: Start inline, extract only if >30 lines JSX
