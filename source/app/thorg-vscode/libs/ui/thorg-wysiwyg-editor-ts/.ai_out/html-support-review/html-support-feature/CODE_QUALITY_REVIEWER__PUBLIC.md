# Code Quality Review: HTML Support Feature

## Summary

This PR adds support for inline HTML elements in the WYSIWYG editor using a "surgical" approach with dedicated handlers for specific elements. The implementation spans three phases:

1. **Phase 1**: `<img>` with dimensions and `<br>` line break support
2. **Phase 2**: Text formatting marks (`<ins>`, `<u>`, `<mark>`, `<kbd>`)
3. **Phase 3**: Subscript/superscript (`<sub>`, `<sup>`)

**Overall Assessment: PASS**

The code is well-architected with clear separation of concerns. The surgical approach (only parsing specific elements rather than generic HTML passthrough) is inherently secure and testable. The plugin ordering split (remark plugins before commonmark, schema plugins after) addresses a real ordering constraint correctly.

---

## CRITICAL Issues

None identified.

---

## IMPORTANT Issues

### 1. Code Duplication in Mark Schema Files

**Files affected:**
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/insertMark.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/highlightMark.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/kbdMark.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/subMark.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/supMark.ts`

All five mark schema files follow an identical pattern with only the type name and HTML tags differing. This violates DRY significantly.

**Current pattern (repeated 5 times):**
```typescript
export const highlightMark = $markSchema('highlight', () => ({
  parseDOM: [{ tag: 'mark' }],
  toDOM: () => ['mark', 0],
  parseMarkdown: {
    match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
      return (
        typeof mdastNode === 'object' &&
        mdastNode !== null &&
        'type' in mdastNode &&
        (mdastNode as { type: unknown }).type === 'highlight'
      );
    },
    runner: (state, node, type) => {
      const markNode = node as MarkMdastNode;
      state.openMark(type);
      state.next(markNode.children);
      state.closeMark(type);
    },
  },
  toMarkdown: {
    match: (mark) => mark.type.name === 'highlight',
    runner: (state, mark) => {
      state.withMark(mark, 'html', undefined, {
        open: '<mark>',
        close: '</mark>',
      });
    },
  },
}));
```

**Suggested fix:** Create a factory function:
```typescript
// In a shared file like createMarkSchema.ts
export function createHtmlMarkSchema(config: {
  markName: string;
  mdastType: string;
  htmlTag: string;
  parseDOMSelectors?: Array<{ tag: string } | { style: string }>;
}) {
  const { markName, mdastType, htmlTag, parseDOMSelectors } = config;

  return $markSchema(markName, () => ({
    parseDOM: parseDOMSelectors ?? [{ tag: htmlTag }],
    toDOM: () => [htmlTag, 0],
    parseMarkdown: {
      match: (mdastNode: unknown): mdastNode is MarkMdastNode => {
        return (
          typeof mdastNode === 'object' &&
          mdastNode !== null &&
          'type' in mdastNode &&
          (mdastNode as { type: unknown }).type === mdastType
        );
      },
      runner: (state, node, type) => {
        const markNode = node as MarkMdastNode;
        state.openMark(type);
        state.next(markNode.children);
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

// Usage:
export const highlightMark = createHtmlMarkSchema({
  markName: 'highlight',
  mdastType: 'highlight',
  htmlTag: 'mark',
});

export const insertMark = createHtmlMarkSchema({
  markName: 'insert',
  mdastType: 'insert',
  htmlTag: 'ins',
  parseDOMSelectors: [{ tag: 'ins' }, { tag: 'u' }, { style: 'text-decoration=underline' }],
});
```

This would reduce ~250 lines of duplicated schema code to ~50 lines.

### 2. Significant Test Code Duplication

**Files affected:**
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/highlightMark.test.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/insertMark.test.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/kbdMark.test.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/subMark.test.ts`
- `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/supMark.test.ts`

All five test files are nearly identical, testing the same patterns with different type names. Per CLAUDE.md guidelines ("DRY: removing duplication in the change and pre-existing code that you are touching"), this should use parameterized/data-driven tests.

**Suggested fix:** Use a single parameterized test file:
```typescript
describe.each([
  { markName: 'highlight', mdastType: 'highlight', htmlTag: 'mark' },
  { markName: 'insert', mdastType: 'insert', htmlTag: 'ins' },
  { markName: 'kbd', mdastType: 'kbd', htmlTag: 'kbd' },
  { markName: 'subscript', mdastType: 'subscript', htmlTag: 'sub' },
  { markName: 'superscript', mdastType: 'superscript', htmlTag: 'sup' },
])('$markName mark schema', ({ markName, mdastType, htmlTag }) => {
  // All common tests here with variables
});
```

### 3. Deprecated Export Kept in Index

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/index.ts` (lines 2411-2419)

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

Per CLAUDE.md: "Avoid @Deprecated usage". Since this is a new plugin (not existing code), there's no backward compatibility concern. Remove it now rather than shipping deprecated code from the start.

---

## OPTIONAL Suggestions

### 1. Unused Parameter in insertMark.ts

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/plugins/html-elements/marks/insertMark.ts` (line 3113)

```typescript
runner: (state, mark, node) => {  // 'node' is unused
```

The `node` parameter is not used. Remove it to avoid confusion:
```typescript
runner: (state, mark) => {
```

### 2. HtmlTestPage Duplicates DevBootstrapApp Logic

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/dev/HtmlTestPage.tsx`

The `HtmlTestPage` component duplicates most of the sync logic from `DevBootstrapApp`. Consider extracting shared logic into a hook or composing with a common wrapper.

### 3. Inline Styles in App.tsx Navigation

**File:** `/home/nickolaykondratyev/git_repos/thorg_thorg-wysiwyg-editor-ts-mirror-3/src/App.tsx` (lines 42-58)

The navigation button uses inline styles. Since this is development/test code, it's acceptable, but consider using the existing CSS file for consistency with the rest of the dev components.

---

## Documentation

The `CLAUDE.md` file in the `html-elements` directory is excellent:
- Clear phase documentation
- Data flow diagrams
- Troubleshooting section
- Testing guidance

The `SPIKE_FINDINGS.md` provides valuable context on the MDAST structure investigation.

---

## Architecture Assessment

**Strengths:**
1. **Security by design**: Only implemented elements are parsed (no generic HTML passthrough)
2. **Clean separation**: Remark plugins vs schema plugins with clear ordering requirements
3. **Round-trip fidelity**: HTML elements maintain their format through edit cycles
4. **Extensibility**: The tag map pattern makes adding new marks straightforward

**The plugin split (remark before commonmark, schema after) is well-documented and correctly addresses the ordering constraint where commonmark's `remarkPreserveEmptyLinePlugin` removes `<br>` nodes.**

---

## Final Verdict

**PASS** with recommendations:
1. **Should fix**: DRY up the mark schema files using a factory function
2. **Should fix**: DRY up the mark test files using parameterized tests
3. **Should fix**: Remove the deprecated `htmlElementsPlugin` export
4. **Nice to have**: Clean up unused parameter, consider extracting shared HtmlTestPage logic