# DRY Review: HTML Support Feature

**Reviewer:** DRY_REVIEWER
**Branch:** html-support-feature
**Diversion Commit:** 98b131bc931eff0af9a0332b44d1137833fcb149

---

## Executive Summary

**Overall Assessment: PASS with OPTIONAL suggestions**

The HTML support feature demonstrates **good architectural decisions** regarding DRY. The code follows a consistent pattern-based approach that balances abstraction with explicitness. While there are opportunities for minor consolidation, the current structure is appropriate for maintainability and does not violate the DRY principle in terms of **knowledge duplication**.

---

## Detailed Analysis

### 1. Mark Schema Pattern (highlightMark, insertMark, kbdMark, subMark, supMark)

**Pattern Observed:**
Each mark schema file follows an identical structure:
- `$markSchema(name, () => ({ parseDOM, toDOM, parseMarkdown, toMarkdown }))`
- Each has identical `parseMarkdown.runner` logic: `openMark -> next(children) -> closeMark`
- Each has identical `toMarkdown.runner` logic: `state.withMark(mark, 'html', undefined, { open, close })`

**DRY Assessment: NOT A VIOLATION**

**Reasoning:**
This is an example where **code looks similar but represents DIFFERENT knowledge**. Each mark schema:
1. Defines a **distinct semantic element** (highlight, insert, kbd, subscript, superscript)
2. Has **independent evolution paths** - a change to how `<kbd>` renders does not affect how `<sub>` renders
3. Maps to **different HTML tags** and **different MDAST types**

The key DRY question: *"Will these change together or separately?"*

Answer: **Separately.** If we need to add attributes to `<ins>` (e.g., `datetime`), that change does not affect other marks. Each mark is a distinct piece of knowledge about how that HTML element works.

**Creating a factory function** like `createSimpleMark(name, tag, mdastType)` would:
- Add indirection without benefit
- Make individual customization harder
- Violate YAGNI if we never need to add more marks

**Verdict:** Acceptable duplication of code, not knowledge duplication.

---

### 2. Mark Test Files (highlightMark.test.ts, insertMark.test.ts, etc.)

**Pattern Observed:**
Each mark test file contains:
- Nearly identical `MockState` interface
- Nearly identical helper functions: `parseMarkdownMatch`, `parseMarkdownRunner`, `toMarkdownMatch`, `toMarkdownRunner`
- Similar test structure with GIVEN/WHEN/THEN

**DRY Assessment: OPTIONAL improvement opportunity**

**Reasoning:**
While the test files have similar structure, they test **independent behavior** of each mark. The duplicated helper functions (`parseMarkdownMatch`, etc.) simulate the schema logic for isolation testing.

**However**, there is an opportunity to extract common test utilities:

```typescript
// Potential shared test helper (src/plugins/html-elements/marks/testUtils.ts)
export function createMarkMatchTester(typeName: string) {
  return (mdastNode: unknown): boolean => {
    return (
      typeof mdastNode === 'object' &&
      mdastNode !== null &&
      'type' in mdastNode &&
      (mdastNode as { type: unknown }).type === typeName
    );
  };
}
```

**BUT:** The current approach has benefits:
1. Each test file is **self-contained** and easy to understand
2. Tests are explicit about what they're testing
3. No shared test state that could cause subtle bugs

**Verdict:** OPTIONAL. The duplication is acceptable for test code. Extraction would be a minor improvement, not a requirement.

---

### 3. Remark Plugin Pattern (remarkHtmlImg, remarkHtmlBr)

**Pattern Observed:**
Both plugins use `visit(tree, 'html', ...)` and have:
- Guard clause for undefined parent/index
- Tag detection logic
- Root-level paragraph wrapping for inline nodes

**DRY Assessment: NOT A VIOLATION**

**Reasoning:**
1. `remarkHtmlImg` handles **image** elements with **attribute extraction** (src, width, height, alt, title)
2. `remarkHtmlBr` handles **break** elements with **no attributes**
3. `remarkHtmlMarks` handles **mark elements** with **stack-based parsing for nesting**

These are three fundamentally different parsing strategies. The only shared pattern is the guard clause and visit pattern, which is standard remark plugin boilerplate.

The root-level paragraph wrapping logic appears in both img and br plugins:
```typescript
if (parent.type === 'root') {
  const paragraphNode = {
    type: 'paragraph' as const,
    children: [nodeToInsert],
  };
  parent.children.splice(index, 1, paragraphNode as unknown as Html);
}
```

**This could be extracted** to a shared utility, BUT:
- It's 5-6 lines of code
- It appears in only 2 places
- The logic is slightly different between them (different node types)
- Extracting it adds indirection for minimal benefit

**Verdict:** Acceptable. The pattern is similar but the knowledge is different.

---

### 4. HtmlTestPage vs DevBootstrapApp

**Pattern Observed:**
`HtmlTestPage` and `DevBootstrapApp` share:
- Similar state management (`markdown`, `isVscodeActive`)
- Similar callbacks (`handleVSCChange`, `handleWysiwygEdit`)
- Same layout structure (left/right panels with same CSS classes)
- Same CSS file import

**DRY Assessment: OPTIONAL improvement opportunity**

**Reasoning:**
The `HtmlTestPage` appears to be a **copy-paste-modify** of `DevBootstrapApp`:
- Removed wiki link handling
- Changed the initial markdown content
- Changed the header title
- Added a back button

**Question:** *Will these change together or separately?*

Answer: **Mostly separately.** They serve different purposes:
- `DevBootstrapApp` is the main dev testing harness
- `HtmlTestPage` is specifically for HTML element testing

**However**, if someone fixes a bug in the sync guard pattern in one file, they might forget the other.

**Potential Refactoring:**
Extract a shared `TwoColumnEditorLayout` component:
```typescript
interface TwoColumnEditorLayoutProps {
  initialMarkdown: string;
  headerContent: React.ReactNode;
  wikiLinkResolver?: WikiLinkResolver;
  currentNoteId?: string;
  onWikiLinkClick?: (target: WikiLinkTarget) => void;
}
```

**BUT:** This adds complexity for a dev-only component. The duplication is contained to dev testing infrastructure, not production code.

**Verdict:** OPTIONAL. Acceptable for dev code. Consider extraction if more test pages are added.

---

### 5. escapeHtmlAttr Function

**Location:** `extendedImageSchema.ts` and `extendedImageSchema.test.ts`

**Pattern Observed:**
The `escapeHtmlAttr` function is defined in the schema file and duplicated in the test file for isolation testing.

**DRY Assessment: ACCEPTABLE**

**Reasoning:**
The function in the test file is explicitly simulating the implementation logic for isolation testing. This is a common and acceptable pattern - tests should not import implementation details to avoid coupling.

**Verdict:** Acceptable.

---

### 6. parseMarkdown and transformHtmlBrNodes/transformHtmlImgNodes in Tests

**Pattern Observed:**
Test files contain helper functions that simulate the plugin behavior:
- `transformHtmlBrNodes` in `remarkHtmlBr.test.ts`
- `transformHtmlImgNodes` in `remarkHtmlImg.test.ts`
- `parseMarkdown` helper appears in multiple test files

**DRY Assessment: ACCEPTABLE**

**Reasoning:**
These test helpers serve to:
1. Test the transformation logic in isolation without full Milkdown setup
2. Document the expected behavior
3. Provide fast unit tests

The `parseMarkdown` helper is simple boilerplate (`unified().use(remarkParse).parse(markdown)`) that appears in multiple test files. This could be extracted but the benefit is minimal.

**Verdict:** Acceptable for test code.

---

## Summary

| Category | Issue | Severity |
|----------|-------|----------|
| Mark Schemas | Similar structure across 5 files | NOT A VIOLATION - different knowledge |
| Mark Tests | Duplicated test utilities | OPTIONAL - acceptable for test isolation |
| Remark Plugins | Similar visit pattern | NOT A VIOLATION - different parsing strategies |
| HtmlTestPage/DevBootstrapApp | Similar layout structure | OPTIONAL - dev-only code |
| escapeHtmlAttr | Duplicated in test | ACCEPTABLE - isolation testing pattern |
| Test helpers | parseMarkdown duplicated | ACCEPTABLE - minimal boilerplate |

---

## CRITICAL Issues

**None.**

---

## IMPORTANT Issues

**None.**

---

## OPTIONAL Suggestions

1. **Consider extracting TwoColumnEditorLayout** if more test pages are added to `/src/dev/`. Current duplication is acceptable for 2 instances.

2. **Consider creating shared test utilities** for mark testing if more marks are added:
   - `createMarkMatchTester(typeName: string)`
   - `createMockState()` factory

3. **Consider extracting the root-level paragraph wrapping** pattern if more remark plugins need it, but only if a third instance appears (Rule of Three).

---

## Conclusion

The HTML support feature is **well-architected from a DRY perspective**. The similar-looking code across mark schemas and remark plugins represents **different knowledge domains** that will evolve independently. This is exactly the kind of situation where premature abstraction would harm maintainability.

The code follows the principle that **DRY is about knowledge duplication, not code duplication**. The repeated patterns are explicit, easy to understand, and correctly represent distinct concepts.

**PASS**
