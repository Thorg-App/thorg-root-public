# Phase 3: NodeView with Async Resolution

**Reference**: [wiki-link-high-level-plan.md](../../wiki-link-high-level-plan.md) > Implementation Phases > Phase 3

---

## Objective

Replace basic wiki-link rendering with React NodeView supporting async metadata resolution, visual states, and click handling.

---

## Key Deliverables

1. **WikiLinkContext**: React Context providing resolver/config/callbacks to NodeViews
2. **WikiLinkView**: React NodeView component with async title loading
3. **WikiLinkLoading**: Component shown during resolution
4. **Click handler integration**: Emit `onWikiLinkClick` callback
5. **Visual states**: Loading, resolved, broken, error CSS classes

---

## Requirements

### WikiLinkContext
- Provide: `resolver`, `config`, `onWikiLinkClick`, `ancestorPath`
- Wrap editor with context provider when resolver is provided
- `ancestorPath` initialized with `currentNoteId` prop

### WikiLinkView (React NodeView)
- Call `resolver.getMetadataForWikiLink()` on mount
- Show `WikiLinkLoading` during async resolution
- Apply CSS class based on resolution result:
  - `.loading`: During resolution
  - `.resolved`: Metadata returned (display title)
  - `.broken`: null returned (note doesn't exist)
  - `.error`: Promise rejected
- On click: call `onWikiLinkClick(wikiLinkTarget)`

### WikiLinkLoading Component
- Display: alias (if present) or target text
- Apply `.wikiLink.loading` CSS class
- Minimal visual impact (~30ms typical resolution)

### Props Extension
- `ThorgMarkdownEditor` accepts: `wikiLinkResolver?`, `wikiLinkConfig?`, `currentNoteId`, `onWikiLinkClick?`
- Plugin conditionally loaded when resolver provided

---

## Acceptance Criteria

- [ ] Wiki links show title from `getMetadataForWikiLink()` result
- [ ] Loading state briefly visible (CSS class applied)
- [ ] Non-existent links show broken state with "(create)" indicator
- [ ] Resolution errors show error state styling
- [ ] Clicking wiki link triggers `onWikiLinkClick` callback
- [ ] Context provides resolver to all WikiLinkView instances
- [ ] `currentNoteId` prop passed and stored in context
- [ ] DevBootstrapApp navigation works: click link → navigate to note
- [ ] Integration tests: mock resolver → verify correct title display
- [ ] Integration tests: null resolution → verify broken state
- [ ] Integration tests: click → verify callback with correct WikiLinkTarget

---

## Architecture Notes

- Use `@prosemirror-adapter/react` for NodeView integration
- WikiLinkView is functional component using hooks
- Consumer (DevBootstrapApp) demonstrates click handling pattern

---

## Out of Scope (This Phase)

- Transclusion (Phase 4)
- Loop detection (Phase 4—needed for transclusion)
- Alias configuration flexibility (Phase 5)
