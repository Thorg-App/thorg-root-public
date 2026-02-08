# UI Specialist Review: HTML Support Feature

**Branch:** `html-support-feature`
**Review Date:** 2026-01-25
**Reviewer:** UI_SPECIALIST_REVIEWER

## Summary

This PR implements comprehensive HTML inline element support for the WYSIWYG editor across three phases:
1. **Phase 1**: `<img>` with dimensions and `<br>` line breaks
2. **Phase 2**: Text formatting marks (`<mark>`, `<ins>`, `<u>`, `<kbd>`)
3. **Phase 3**: Subscript/superscript (`<sub>`, `<sup>`)

The implementation uses a "surgical" approach with dedicated handlers per element rather than generic HTML passthrough. This is a sound architecture choice that provides security (only implemented elements work), testability, and preserves round-trip fidelity.

**Overall Assessment: PASS**

The implementation is well-structured, follows Milkdown patterns correctly, and has comprehensive test coverage. The plugin ordering solution (remark plugins BEFORE commonmark, schemas AFTER) is a clever fix for the `<br>` disappearing issue.

---

## CRITICAL Issues

None identified.

---

## IMPORTANT Issues

### 1. Deprecated Export Still Present

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/index.ts` (lines 112-119)

The code exports a deprecated `htmlElementsPlugin` with a `@deprecated` JSDoc tag:

```typescript
/**
 * @deprecated Use `htmlElementsRemarkPlugins` and `htmlElementsSchemaPlugins` separately.
 * This combined plugin is kept for backward compatibility but may not work correctly
 * for `<br>` tags due to plugin ordering issues with commonmark.
 */
export const htmlElementsPlugin: MilkdownPlugin[] = [
  ...htmlElementsRemarkPlugins,
  ...htmlElementsSchemaPlugins,
];
```

Per CLAUDE.md "Clean Changes: Avoid @Deprecated" principle, this should be removed rather than marked deprecated. Since this is a new plugin (not a breaking change to existing consumers), there's no need for backward compatibility.

**Recommendation:** Remove the deprecated export entirely.

### 2. Unused Parameter in toMarkdown Runner

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/insertMark.ts` (line 49)

```typescript
runner: (state, mark, node) => {
  // Open HTML tag
  state.withMark(mark, 'html', undefined, {
    open: '<ins>',
    close: '</ins>',
  });
},
```

The `node` parameter is declared but never used. This is inconsistent with other mark implementations (e.g., `highlightMark.ts`, `kbdMark.ts`) which don't declare this parameter.

**Recommendation:** Remove the unused `node` parameter for consistency.

### 3. Edge Case: Mismatched Tag Handling

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/remarkHtmlMarks.ts`

The spike findings document mentions mismatched nesting as an edge case:
> `<mark><ins>text</mark></ins>` - process in order, may not render perfectly

The current implementation uses a simple stack where closing tags only match if they correspond to the most recent opening tag. This means `<mark><ins>text</mark></ins>` would leave `<ins>` unclosed. While this is documented behavior, consider if this could cause issues with malformed content from external sources.

**Impact:** Low - The behavior is documented and follows the "80/20" principle. Users copying malformed HTML is rare.

**Recommendation:** Accept as-is, but consider adding a test case to document this behavior explicitly.

---

## Suggestions

### 1. DRY Opportunity: Mark Schema Pattern

The mark schemas (`insertMark.ts`, `highlightMark.ts`, `kbdMark.ts`, `subMark.ts`, `supMark.ts`) follow an identical pattern. Consider creating a factory function to reduce duplication:

```typescript
// Potential DRY improvement (optional)
function createHtmlMarkSchema(
  markName: string,
  mdastType: string,
  htmlTag: string
) {
  return $markSchema(markName, () => ({
    parseDOM: [{ tag: htmlTag }],
    toDOM: () => [htmlTag, 0],
    parseMarkdown: {
      match: (node: unknown): node is MarkMdastNode => {
        return /* type check for mdastType */;
      },
      runner: (state, node, type) => {
        state.openMark(type);
        state.next((node as MarkMdastNode).children);
        state.closeMark(type);
      },
    },
    toMarkdown: {
      match: (mark) => mark.type.name === markName,
      runner: (state, mark) => {
        state.withMark(mark, 'html', undefined, {
          open: `<${htmlTag}>`,
          close: `</${htmlTag}>`,
        });
      },
    },
  }));
}
```

**Impact:** Medium - Would reduce ~250 lines of near-identical code across 5 files.

**Recommendation:** Consider for a follow-up refactoring task. The current implementation is correct and testable; DRY improvement can be done later.

### 2. Test Coverage: Round-Trip Testing

The integration tests verify DOM rendering but note that "Full round-trip testing is done via Playwright." Ensure Playwright tests exist or are planned for:
- `<br>` preserving as `<br>` (not converting to markdown hard break)
- `<img>` with dimensions preserving as HTML
- Mark elements preserving through edit cycles

### 3. CSS Specificity

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/htmlElements.css`

The CSS uses `.ProseMirror` prefix which is good. The dark mode support uses `prefers-color-scheme` which may conflict if the editor is embedded in a page with its own theming system. Consider making dark mode opt-in via a CSS class if this becomes an issue.

### 4. Security Note - Properly Handled

The `escapeHtmlAttr` function in `extendedImageSchema.ts` correctly escapes `&`, `"`, `<`, and `>`. The surgical approach inherently provides security by only parsing specific known elements. This is well-implemented.

---

## Architecture Compliance

The implementation correctly follows Milkdown patterns:

1. **Data Flow**: `Markdown -> MDAST (remark plugins) -> ProseMirror (schema) -> DOM -> MDAST (toMarkdown) -> Markdown`

2. **Plugin Ordering**: The split into `htmlElementsRemarkPlugins` (before commonmark) and `htmlElementsSchemaPlugins` (after commonmark) is the correct solution for the `<br>` disappearing issue.

3. **Schema Replacement**: Using `$nodeSchema` with the same name as commonmark's built-in schemas correctly replaces them (last-registered-wins).

4. **Mark vs Node Decision**: Correct choice to implement text formatting as marks (allows cursor movement within, composition with other marks) vs nodes for `<img>` and `<br>` (atomic, non-editable content).

---

## Documentation Quality

The CLAUDE.md in `/src/plugins/html-elements/` is excellent:
- Clear phase breakdown
- Data flow diagrams
- Usage examples with critical ordering notes
- Troubleshooting section
- Security considerations

The spike findings document (`SPIKE_FINDINGS.md`) provides valuable context for the mark parsing approach.

---

## Final Assessment: PASS

The implementation is solid, well-tested, and follows established patterns. The IMPORTANT issues are minor and don't block the feature. The DRY suggestion can be addressed in a follow-up.

**Strengths:**
- Surgical approach provides security without sanitizer
- Comprehensive test coverage
- Well-documented architecture decisions
- Correct handling of the commonmark plugin ordering issue

**Minor Items to Address:**
1. Remove deprecated `htmlElementsPlugin` export
2. Remove unused `node` parameter in `insertMark.ts`
