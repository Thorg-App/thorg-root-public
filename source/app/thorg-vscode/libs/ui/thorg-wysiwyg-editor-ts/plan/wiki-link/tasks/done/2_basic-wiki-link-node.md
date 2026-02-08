# Phase 2: Basic Wiki Link Node

**Reference**: [wiki-link-high-level-plan.md](../../wiki-link-high-level-plan.md) > Implementation Phases > Phase 2

---

## Objective

Implement wiki-link parsing and rendering as proof of concept—**without async resolution**.

This phase proves the Milkdown plugin architecture works before adding complexity.

---

## Key Deliverables

1. **Remark plugin**: Parse `[[target]]` syntax to MDAST
2. **ProseMirror node**: Schema definition for wiki-link
3. **Basic rendering**: Display wiki links with CSS classes
4. **Input rule**: Live typing creates wiki-link nodes

---

## Requirements

### Remark Plugin (`remarkWikiLink`)
- Parse `[[target]]` and `[[target|alias]]` syntax
- Create MDAST node with `type: 'wikiLink'`
- Store `target` and optional `alias` in node

### ProseMirror Node (`wikiLinkNode`)
- Inline, atomic node (cursor can't enter)
- Attributes: `target`, `alias`
- `parseMarkdown`: Match MDAST type, extract target/alias
- `toMarkdown`: Serialize back to `[[target]]` or `[[target|alias]]`

### Rendering
- Apply `.wikiLink` class from CSS foundation
- Display: alias if present, otherwise target
- Clickable cursor style

### Input Rule
- Trigger on `]]` completion
- Create wiki-link node from typed `[[target]]`

---

## Acceptance Criteria

- [ ] `[[welcome]]` in markdown parses and renders as wiki-link node
- [ ] `[[target|alias]]` renders displaying the alias
- [ ] Wiki-link nodes serialize back to correct markdown syntax
- [ ] Typing `[[test]]` in editor creates wiki-link node (input rule)
- [ ] CSS classes applied: `.wikiLink` visible in DOM
- [ ] Unit tests: remark parsing extracts target/alias correctly
- [ ] Unit tests: round-trip markdown → editor → markdown preserves links
- [ ] Plugin conditionally loads (only when resolver provided in future)

---

## Architecture Notes

- Plugin files in `src/plugins/wiki-link/` or similar
- No async calls yet—this is static rendering
- Click handler wired but only logs to console (no navigation)

---

## Out of Scope (This Phase)

- Async title resolution (Phase 3)
- WikiLinkContext / WikiLinkView React NodeView (Phase 3)
- Loading/broken/error states (Phase 3)
- Transclusion (Phase 4)
- Alias configuration (Phase 5)
