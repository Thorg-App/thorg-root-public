# Phase 5: Alias Configuration

**Reference**: [wiki-link-high-level-plan.md](../../wiki-link-high-level-plan.md) > Implementation Phases > Phase 5

---

## Objective

Add configurable alias position support for wiki-link syntax.

---

## Key Deliverables

1. **WikiLinkConfig interface**: Configuration options for alias handling
2. **Alias parsing**: Respect `aliasPosition` setting
3. **Tests**: Both alias position modes work correctly

---

## Requirements

### WikiLinkConfig
```typescript
interface WikiLinkConfig {
  aliasPosition: 'afterTarget' | 'beforeTarget';
}
```

- `afterTarget`: `[[target|alias]]` (default, matches Obsidian)
- `beforeTarget`: `[[alias|target]]` (matches some other wikis)

### Parsing Updates
- Remark plugin reads config from context
- Correctly extracts target vs alias based on `aliasPosition`
- PIPE character (`|`) constant: `WIKI_LINK_ALIAS_DIVIDER`

### Serialization Updates
- `toMarkdown` outputs in configured format
- Round-trip preserves alias position preference

---

## Acceptance Criteria

- [ ] `afterTarget` config: `[[note|display]]` → target="note", alias="display"
- [ ] `beforeTarget` config: `[[display|note]]` → target="note", alias="display"
- [ ] Config passed via `wikiLinkConfig` prop on `ThorgMarkdownEditor`
- [ ] Default config is `afterTarget` when not specified
- [ ] Serialization respects configured format
- [ ] Unit tests: both parsing modes with various inputs
- [ ] Unit tests: round-trip preserves content in both modes
- [ ] `WIKI_LINK_ALIAS_DIVIDER` constant exported from ThorgMarkdownEditorConstants

---

## Architecture Notes

- Config flows through WikiLinkContext to all wiki-link components
- Parsing logic isolated—easy to modify without affecting rendering
- Config is per-editor (via props), not global

---

## Out of Scope

- Dynamic config changes (editor recreated on config change is acceptable)
- Alternative divider characters (PIPE is standard)
- Alias autocompletion (V2)
