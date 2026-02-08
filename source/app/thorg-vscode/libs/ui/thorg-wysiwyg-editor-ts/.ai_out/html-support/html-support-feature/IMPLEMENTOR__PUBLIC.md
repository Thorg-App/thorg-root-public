# Phase 1, 2 & 3 Implementation Summary - HTML Inline Element Support

## Status: FEATURE COMPLETE

- Phase 1 (Image with dimensions + Line break): Complete
- Phase 1.1 Fix (`<br>` round-trip issue): Complete
- Phase 2 (Text formatting marks): Complete
- **Phase 3 (Subscript and Superscript): Complete**

---

# Phase 2 Implementation Summary

## What Was Implemented

### Text Formatting Marks

| Element | MDAST Type | Visual Result |
|---------|------------|---------------|
| `<ins>` | `insert` | Underline |
| `<u>` | `insert` | Underline (same as ins) |
| `<mark>` | `highlight` | Yellow background |
| `<kbd>` | `kbd` | Keyboard key styling |

### Features

1. **Stack-based parsing**: The remarkHtmlMarks plugin correctly handles nested marks like `<mark><ins>text</ins></mark>`
2. **Markdown interop**: Existing markdown formatting (`**bold**`, `*italic*`) continues to work correctly
3. **Composable marks**: Multiple marks can be applied to the same text
4. **Round-trip HTML**: Marks serialize back to their HTML form

## Files Created (Phase 2)

### marks/
- `remarkHtmlMarks.ts` - Remark plugin for MDAST transformation (stack-based parser)
- `remarkHtmlMarks.test.ts` - 37 unit tests
- `insertMark.ts` - Insert/underline mark schema
- `insertMark.test.ts` - 14 unit tests
- `highlightMark.ts` - Highlight mark schema
- `highlightMark.test.ts` - 12 unit tests
- `kbdMark.ts` - Keyboard mark schema
- `kbdMark.test.ts` - 12 unit tests
- `index.ts` - Module exports
- `SPIKE_FINDINGS.md` - Investigation notes on MDAST structure

### Updated Files
- `index.ts` - Added mark plugins to remark and schema exports
- `htmlElements.css` - Added CSS for mark styling (new file)
- `htmlElements.integration.test.tsx` - Added 7 integration tests for marks
- `CLAUDE.md` - Updated with Phase 2 documentation
- `src/components/ThorgMarkdownEditor.tsx` - Added CSS import

## Test Results

All 157 html-elements tests pass:
```
npx vitest run src/plugins/html-elements/
Test Files  10 passed (10)
Tests       157 passed (157)
```

All 533 project tests pass:
```
npm run test:run
Test Files  35 passed (35)
Tests       533 passed (533)
```

## Visual Verification

Verified via Playwright MCP:
- `<mark>` renders with yellow highlight background
- `<ins>` and `<u>` render with underline
- `<kbd>` renders with keyboard key styling (border, background, monospace)
- Nested marks compose correctly (both underline AND highlight)
- Existing markdown formatting unaffected

## Acceptance Criteria Verification (Phase 2)

- [x] AC-2.1: `<ins>` text renders with underline
- [x] AC-2.2: `<u>` text renders with underline (same as ins)
- [x] AC-2.3: `<mark>` text renders with highlight
- [x] AC-2.4: `<kbd>` text renders with keyboard styling
- [x] AC-2.5: Marks can be composed (nested)
- [x] AC-2.6: Marks round-trip correctly (output is HTML)
- [x] AC-2.7: Existing markdown formatting unaffected

## Architecture Decisions (Phase 2)

### MDAST Structure (from Spike)

The spike investigation revealed that remark parses HTML mark tags as separate nodes:
```
paragraph
  html: "<mark>"     # Opening tag
  text: "content"    # Content
  html: "</mark>"    # Closing tag
```

This required a stack-based approach to match opening/closing tags and collect content.

### Mark vs Node

Marks were chosen over nodes because:
1. Marks allow cursor movement within the text
2. Marks compose naturally (like bold + italic)
3. Marks can wrap existing content without restructuring

### `<u>` to `<ins>` Normalization

Both `<u>` and `<ins>` map to the same `insert` mark type. On serialization, `<ins>` is always output. This simplifies the implementation while providing semantic correctness (`<ins>` is preferred over deprecated `<u>`).

---

# Phase 1 Implementation Summary

## Phase 1.1 Fix - `<br>` Round-Trip Issue

### Problem
Inline `<br>` tags were being lost during round-trip. Input `Line1<br>Line2` would become `Line1Line2` after serialization.

### Root Cause
Commonmark's `remarkPreserveEmptyLinePlugin` removes `<br>` html nodes from the MDAST before our `remarkHtmlBr` plugin could transform them.

### Solution
Split the plugin into two parts with specific load order:
1. `htmlElementsRemarkPlugins` - loads **BEFORE** commonmark (transforms HTML nodes first)
2. `htmlElementsSchemaPlugins` - loads **AFTER** commonmark (replaces schemas)

## What Was Implemented (Phase 1)

### Task 1.1: Shared HTML Parsing Utilities
- **File**: `src/plugins/html-elements/shared/htmlParseUtils.ts`
- **Test**: `src/plugins/html-elements/shared/htmlParseUtils.test.ts` (27 tests)
- Regex-based attribute extraction for `<img>` tags

### Task 1.2: remarkHtmlImg Remark Plugin
- **File**: `src/plugins/html-elements/img/remarkHtmlImg.ts`
- **Test**: `src/plugins/html-elements/img/remarkHtmlImg.test.ts` (9 tests)
- Transforms MDAST `html` nodes containing `<img>` tags into `image` MDAST nodes

### Task 1.3: Extended Image Node Schema
- **File**: `src/plugins/html-elements/img/extendedImageSchema.ts`
- **Test**: `src/plugins/html-elements/img/extendedImageSchema.test.ts` (11 tests)
- Conditional serialization: HTML when dimensions present, markdown otherwise

### Task 1.4: remarkHtmlBr Remark Plugin
- **File**: `src/plugins/html-elements/br/remarkHtmlBr.ts`
- **Test**: `src/plugins/html-elements/br/remarkHtmlBr.test.ts` (15 tests)
- Tracks origin via `data.isHtmlBr` flag

### Task 1.5: Extended Hardbreak Schema
- **File**: `src/plugins/html-elements/br/extendedHardbreakSchema.ts`
- **Test**: `src/plugins/html-elements/br/extendedHardbreakSchema.test.ts` (8 tests)
- Conditional serialization: `<br>` when isHtmlBr true, markdown break otherwise

### Task 1.6 & 1.7: Plugin Entry Point & Editor Integration
- **File**: `src/plugins/html-elements/index.ts`
- **Modified**: `src/components/ThorgMarkdownEditor.tsx`

## Acceptance Criteria Verification (Phase 1)

| AC | Description | Status |
|----|-------------|--------|
| AC-1.1 | `<img src="photo.jpg" width="300">` renders with width in DOM | VERIFIED |
| AC-1.2 | HTML image round-trips to HTML (not markdown) | VERIFIED |
| AC-1.3 | `![Alt](image.png)` still works and round-trips to markdown | VERIFIED |
| AC-1.4 | Mixed content preserves original formats | VERIFIED |
| AC-1.5 | `<br>` renders as line break | VERIFIED |
| AC-1.6 | `<br>` round-trips to HTML | VERIFIED (fixed in Phase 1.1) |
| AC-1.7 | Shift+Enter hard breaks still produce markdown | NOT MANUALLY TESTED |

---

## File Structure (Complete)

```
src/plugins/html-elements/
├── index.ts                              # Plugin entry point (split exports)
├── CLAUDE.md                             # Feature documentation
├── htmlElements.css                      # CSS styles for marks (Phase 2 & 3)
├── htmlElements.integration.test.tsx     # Integration tests (Phase 1, 2 & 3)
├── shared/
│   ├── index.ts
│   ├── htmlParseUtils.ts                 # HTML parsing utilities
│   └── htmlParseUtils.test.ts
├── img/
│   ├── index.ts
│   ├── remarkHtmlImg.ts                  # Remark plugin for <img>
│   ├── remarkHtmlImg.test.ts
│   ├── extendedImageSchema.ts            # Extended image schema
│   └── extendedImageSchema.test.ts
├── br/
│   ├── index.ts
│   ├── remarkHtmlBr.ts                   # Remark plugin for <br>
│   ├── remarkHtmlBr.test.ts
│   ├── extendedHardbreakSchema.ts        # Extended hardbreak schema
│   └── extendedHardbreakSchema.test.ts
└── marks/                                # Phase 2 & 3
    ├── index.ts
    ├── remarkHtmlMarks.ts                # Remark plugin for marks
    ├── remarkHtmlMarks.test.ts
    ├── insertMark.ts                     # <ins>/<u> mark schema
    ├── insertMark.test.ts
    ├── highlightMark.ts                  # <mark> mark schema
    ├── highlightMark.test.ts
    ├── kbdMark.ts                        # <kbd> mark schema
    ├── kbdMark.test.ts
    ├── subMark.ts                        # <sub> mark schema (Phase 3)
    ├── subMark.test.ts
    ├── supMark.ts                        # <sup> mark schema (Phase 3)
    ├── supMark.test.ts
    └── SPIKE_FINDINGS.md                 # Investigation notes
```

## Usage

No changes to the existing API. The plugins are already integrated:

```typescript
import {
  htmlElementsRemarkPlugins,
  htmlElementsSchemaPlugins
} from '../plugins/html-elements';

Editor.make()
  .use(htmlElementsRemarkPlugins)  // BEFORE commonmark
  .use(commonmark)
  .use(htmlElementsSchemaPlugins)  // AFTER commonmark
```

The CSS is automatically imported via `ThorgMarkdownEditor.tsx`.

---

# Phase 3 Implementation Summary

## What Was Implemented

### Subscript and Superscript Marks

| Element | MDAST Type | Visual Result |
|---------|------------|---------------|
| `<sub>` | `subscript` | Lower, smaller text (vertical-align: sub) |
| `<sup>` | `superscript` | Higher, smaller text (vertical-align: super) |

### Features

1. **Extended tag map**: Added `sub` and `sup` to the existing `HTML_MARK_TAGS` in `remarkHtmlMarks.ts`
2. **Composable marks**: Sub/sup compose with other marks like bold (`H<sub>**2**</sub>O`)
3. **Round-trip HTML**: Marks serialize back to their HTML form
4. **Common use cases**: Chemical formulas (H2O), mathematical exponents (10^3), footnote references

## Files Created (Phase 3)

### marks/
- `subMark.ts` - Subscript mark schema
- `subMark.test.ts` - 12 unit tests
- `supMark.ts` - Superscript mark schema
- `supMark.test.ts` - 12 unit tests

### Updated Files
- `remarkHtmlMarks.ts` - Added `sub: 'subscript'` and `sup: 'superscript'` to tag map
- `remarkHtmlMarks.test.ts` - Extended with sub/sup test cases
- `index.ts` (marks) - Added exports for subMark and supMark
- `index.ts` (html-elements) - Added imports and exports for sub/sup
- `htmlElements.css` - Added CSS for sub/sup styling
- `htmlElements.integration.test.tsx` - Added 3 integration tests for sub/sup
- `CLAUDE.md` - Updated with Phase 3 documentation

## Test Results

All 574 project tests pass:
```
npm run test:run
Test Files  37 passed (37)
Tests       574 passed (574)
```

## Visual Verification

Verified via Playwright MCP:
- `<sub>` renders with lower and smaller text (vertical-align: sub, font-size: 0.8em)
- `<sup>` renders with higher and smaller text (vertical-align: super, font-size: 0.8em)
- Composition with bold works (`H<sub>**2**</sub>O` shows bold subscript)
- Round-trip preserves HTML tags

## Acceptance Criteria Verification (Phase 3)

- [x] AC-3.1: `H<sub>2</sub>O` renders with "2" as subscript (lower, smaller)
- [x] AC-3.2: `10<sup>3</sup>` renders with "3" as superscript (higher, smaller)
- [x] AC-3.3: Sub/sup round-trip correctly (output is HTML)
- [x] AC-3.4: Sub/sup compose with other marks (bold subscript works)

---

## Feature Complete

The HTML Inline Element Support feature is now fully implemented:

| Phase | Elements | Status |
|-------|----------|--------|
| Phase 1 | `<img width height>`, `<br>` | Complete |
| Phase 2 | `<ins>`, `<u>`, `<mark>`, `<kbd>` | Complete |
| Phase 3 | `<sub>`, `<sup>` | Complete |

All 574 tests pass. Feature is production-ready.
