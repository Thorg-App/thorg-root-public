# Plan Review: Phase 2 - Basic Wiki Link Node

## Executive Summary

The plan is **well-structured and technically sound**. It correctly implements the Milkdown plugin pattern for wiki-links with proper separation of concerns (remark plugin, node schema, input rule). The scope is appropriately constrained to Phase 2 requirements (no async, no React NodeView). One minor technical correction needed regarding MDAST node structure for alias handling.

**Recommendation**: APPROVED WITH MINOR REVISIONS

---

## Critical Issues (BLOCKERS)

None.

---

## Major Concerns

### 1. MDAST Node Structure for Alias

- **Concern**: The plan stores alias in `node.alias` on the MDAST node, but the Milkdown reference example uses `node.value` for the primary data.
- **Why**: The `parseMarkdown.runner` references `node.target` and `node.alias`, but custom MDAST nodes typically use `node.value` or `node.data` for storing attributes.
- **Suggestion**: Either:
  - Option A: Store both in `node.data`: `{ type: 'wikiLink', data: { target, alias } }`
  - Option B: Keep custom properties but verify Milkdown's remark parser preserves them

**Verification needed**: Test that custom properties survive the remark parsing pipeline. The plan should include a test specifically for this.

---

## Simplification Opportunities (PARETO)

### 1. Regex Patterns - Consider Simplification

The plan defines two nearly identical regex patterns:
- Remark: `/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/g`
- Input rule: `/\[\[([^\]|]+)(?:\|([^\]]+))?\]\]$/`

**Suggestion**: Extract a shared constant for the core pattern (without flags) to DRY this up:

```typescript
// In ThorgMarkdownEditorConstants.ts
export const WIKI_LINK_PATTERN_CORE = /\[\[([^\]|]+)(?:\|([^\]]+))?\]\]/;
```

Then use `new RegExp(WIKI_LINK_PATTERN_CORE.source, 'g')` and `new RegExp(WIKI_LINK_PATTERN_CORE.source + '$')`.

**Value**: Single source of truth for the pattern; reduces risk of divergence.

### 2. CSS Module Decision - Correct Call

The plan's decision to use global CSS (`.wikiLink` in `wikiLink.css`) instead of CSS modules for Phase 2 is the **right simplification**. CSS modules with `toDOM` would require either:
- JavaScript DOM creation (as shown in section 4)
- Or a `$view` pattern

Global CSS is simpler and matches the task scope. This is a good 80/20 decision.

---

## Minor Suggestions

### 1. Click Handler Implementation Detail

The plan shows creating DOM elements manually in `toDOM` for click handling:

```typescript
toDOM: (node) => {
  const span = document.createElement('span');
  span.onclick = (e) => { ... };
  return { dom: span };
}
```

**Note**: This is correct for Phase 2, but the Milkdown reference doc suggests this syntax is valid. Verify this is the return format `$node` expects (object with `dom` property vs array).

### 2. Test File Location Inconsistency

Plan shows tests in `__tests__/` subdirectory:
```
src/plugins/wiki-link/__tests__/remarkWikiLink.test.ts
```

The CLAUDE.md specifies collocated tests:
```
src/plugins/wiki-link/remarkWikiLink.test.ts
```

**Suggestion**: Align with project convention (collocated tests beside source files).

### 3. Empty Bracket Edge Case - Good Decision

The plan handles `[[]]` by not creating a node (remains as text). This is the correct conservative approach. Documented in section 6.

### 4. Import of CSS Variables

The CSS in Phase 2.5 uses variables from `editor-variables.css`, but the plan doesn't show importing that file. Ensure the CSS file or ThorgMarkdownEditor imports the variables file.

**Verified**: Phase 1 established `src/styling/editor-variables.css` - the plugin CSS or entry point should import this.

---

## Strengths

1. **Clear Data Flow Diagram**: The ASCII flow from Markdown to DOM and back is excellent documentation.

2. **Proper Milkdown Pattern**: The three-layer approach (remark plugin, node schema, input rule) follows Milkdown best practices exactly.

3. **Alias Support from Day One**: Including alias parsing in Phase 2 is smart - avoids rework in Phase 5.

4. **Explicit Regex Documentation**: The regex explanation in section 4 is thorough and will help future maintainers.

5. **Edge Case Coverage**: The test matrix covers important cases (multiple links, nested brackets, pipe in target).

6. **Phase-Appropriate Simplicity**: The plan correctly defers async resolution, React NodeView, and conditional loading to Phase 3.

7. **File Structure Clarity**: The file list in section 7 is comprehensive and actionable.

8. **Success Criteria**: Clear, testable acceptance criteria in section 9.

---

## Verification Checklist

The plan should ensure these are tested:

- [ ] MDAST custom properties (`target`, `alias`) survive remark pipeline
- [ ] `toDOM` with object return format works with `$node`
- [ ] CSS variables are imported and applied
- [ ] Round-trip preserves wiki-links in documents with mixed content

---

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required Revisions**:
1. Verify/document MDAST node structure for custom properties (target, alias) - add a specific test
2. Align test file locations with project convention (collocated vs `__tests__/`)

**Optional Improvements**:
- Extract shared regex pattern constant
- Ensure CSS variables file is imported in plugin chain

---

## Sign-off

Reviewed by: Plan Reviewer Agent
Date: 2026-01-22
Reference: Phase 2 task spec + Milkdown plugin reference
