# Phase 4: Standard Transclusion

**Reference**: [wiki-link-high-level-plan.md](../../wiki-link-high-level-plan.md) > Implementation Phases > Phase 4

---

## Objective

Implement `![[note]]` transclusion with nested Milkdown rendering and path-based loop detection.

---

## Key Deliverables

1. **Remark plugin**: Parse `![[target]]` syntax
2. **ProseMirror node**: `standardTransclusion` schema
3. **StandardTransclusionView**: React NodeView with nested Milkdown
4. **Loop detection**: Path-based using Note IDs via WikiLinkContext
5. **Block rendering**: Bordered container with clickable title header

---

## Requirements

### Remark Plugin (`remarkStandardTransclusion`)
- Parse `![[target]]` and `![[target|alias]]` syntax
- Create MDAST node with `type: 'standardTransclusion'`

### ProseMirror Node (`standardTransclusionNode`)
- Block-level node (not inline)
- Attributes: `target`, `alias`
- Isolating: true (boundary for selection)

### StandardTransclusionView
- Call `resolver.getContent()` on mount
- Render content using nested Milkdown instance (read-only)
- **Read-only enforcement**: ProseMirror's `editable: false` prop
- Nested Milkdown inherits WikiLinkContext with updated `ancestorPath`
- Show loading state during content fetch
- Show error state on fetch failure

### Loop Detection
- Before fetching: check if current note's ID exists in `ancestorPath`
- If loop detected: render message "Transclusion loop detected: A → B → A"
- Apply `.standardTransclusion.loopDetected` CSS class

### Visual Design (from high-level plan)
```
┌─────────────────────────────────────────────────────────────────┐
│                                          [Note Title →]         │
│  Transcluded content (rendered markdown)                        │
└─────────────────────────────────────────────────────────────────┘
```
- Title header: clickable, triggers `onWikiLinkClick`
- Border: all sides, distinguishes from main content

### Inline Context (V1 Behavior)
- When `![[note]]` appears within text (not on own line)
- V1: Break paragraph into: text before → block transclusion → text after
- (V2 will add true inline rendering)

---

## Acceptance Criteria

- [ ] `![[note]]` on own line renders as bordered block with title header
- [ ] Transcluded content displays correctly (wiki links within content work)
- [ ] Nested transclusion renders (`![[a]]` containing `![[b]]` works)
- [ ] Self-reference loop detected and shows message
- [ ] Mutual loop detected: A→B→A shows message at B→A point
- [ ] Title header clickable, triggers `onWikiLinkClick`
- [ ] Transcluded content is read-only
- [ ] CSS classes applied: `.standardTransclusion`, `.standardTransclusionHeader`, etc.
- [ ] Inline context `text ![[note]] more` breaks into three parts (V1)
- [ ] Unit tests: loop detection algorithm with various path scenarios
- [ ] Integration tests: nested transclusion renders correctly
- [ ] Visual tests: transclusion styling matches design spec

---

## Architecture Notes

- Nested Milkdown must use same plugin set (for wiki links in transcluded content)
- `ancestorPath` in context is array of Note IDs (not names)
- Each StandardTransclusionView appends current note's ID to path before rendering children

---

## Out of Scope (This Phase)

- True inline transclusion rendering (V2)
- Editable transclusion (future evolution)
- Other transclusion types (e.g., `c![[children]]`)
