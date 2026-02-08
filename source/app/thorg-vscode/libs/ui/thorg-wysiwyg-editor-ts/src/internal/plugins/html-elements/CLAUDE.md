# HTML Inline Element Support

> **Status**: Phase 1, 2 & 3 Implemented (January 2026)

## Overview

This plugin adds support for inline HTML elements in the WYSIWYG editor. It uses a "surgical" approach - creating dedicated handlers for specific elements rather than generic HTML passthrough. This provides security (only implemented elements work), testability, and preserves round-trip fidelity.

## Phase 1: Image with Dimensions + Line Break

### Supported Elements

| Element | Example | Round-trip |
|---------|---------|------------|
| `<img>` with dimensions | `<img src="x.jpg" width="300">` | HTML |
| `<img>` without dimensions | `<img src="x.jpg">` | HTML |
| Standard markdown image | `![Alt](x.jpg)` | Markdown |
| `<br>` | `line1<br>line2` | HTML |
| Shift+Enter hard break | (user types) | Markdown |

### Key Behaviors

1. **Conditional image serialization**: Images with width/height serialize to HTML; without dimensions, standard markdown images serialize to markdown.

2. **Origin tracking for breaks**: HTML `<br>` tags are tracked separately from markdown hard breaks to ensure correct round-trip.

3. **Schema replacement**: This plugin replaces commonmark's `image` and `hardbreak` schemas with extended versions. Must load AFTER commonmark.

## Phase 2: Text Formatting Marks

### Supported Elements

| Element | Example | Round-trip | Visual Style |
|---------|---------|------------|--------------|
| `<ins>` | `<ins>inserted</ins>` | HTML | Underline |
| `<u>` | `<u>underlined</u>` | HTML (as `<ins>`) | Underline |
| `<mark>` | `<mark>highlighted</mark>` | HTML | Yellow background |
| `<kbd>` | `<kbd>Ctrl</kbd>+<kbd>C</kbd>` | HTML | Keyboard key style |

### Key Behaviors

1. **Marks, not nodes**: Text formatting elements are implemented as ProseMirror marks, allowing composition and cursor movement within.

2. **Stack-based parsing**: The remark plugin uses a stack to handle nested marks correctly.

3. **`<ins>` and `<u>` unified**: Both elements map to the same "insert" mark type, rendering as `<ins>` on output.

4. **Nested marks supported**: `<mark><ins>both</ins></mark>` renders with both highlight and underline.

## Phase 3: Subscript and Superscript

### Supported Elements

| Element | Example | Round-trip | Visual Style |
|---------|---------|------------|--------------|
| `<sub>` | `H<sub>2</sub>O` | HTML | Subscript (lower, smaller) |
| `<sup>` | `10<sup>3</sup>` | HTML | Superscript (higher, smaller) |

### Key Behaviors

1. **Same mark pattern**: Uses the same architecture as Phase 2 marks.

2. **Composable with other marks**: `H<sub><strong>2</strong></sub>O` renders with both subscript and bold.

3. **Common use cases**: Chemical formulas (H2O), mathematical exponents (10^3), footnote references.

## Quick Reference

| File | Purpose |
|------|---------|
| `index.ts` | Plugin entry point, exports split plugins |
| `htmlElements.integration.test.tsx` | Integration tests for rendering |
| `htmlElements.css` | CSS styles for marks |
| **img/** | |
| `remarkHtmlImg.ts` | Remark plugin: HTML `<img>` → extended image MDAST |
| `extendedImageSchema.ts` | ProseMirror schema with width/height |
| **br/** | |
| `remarkHtmlBr.ts` | Remark plugin: HTML `<br>` → break MDAST with flag |
| `extendedHardbreakSchema.ts` | ProseMirror schema with isHtmlBr |
| **marks/** | |
| `remarkHtmlMarks.ts` | Remark plugin: HTML mark tags → MDAST mark nodes |
| `insertMark.ts` | ProseMirror mark for `<ins>` and `<u>` |
| `highlightMark.ts` | ProseMirror mark for `<mark>` |
| `kbdMark.ts` | ProseMirror mark for `<kbd>` |
| `subMark.ts` | ProseMirror mark for `<sub>` |
| `supMark.ts` | ProseMirror mark for `<sup>` |
| `SPIKE_FINDINGS.md` | Investigation notes on MDAST mark structure |
| **shared/** | |
| `htmlParseUtils.ts` | Regex-based HTML attribute extraction |

## Architecture

### Data Flow: HTML Image

```
Input: <img src="photo.jpg" width="300">

→ remarkHtmlImg       Transforms html node to image MDAST with width/height
→ extendedImageSchema MDAST → PM node with attrs: { src, width, height }
→ toDOM               Renders <img src="..." width="300">
→ toMarkdown          If width/height: output HTML; else: output markdown
```

### Data Flow: Line Break

```
Input: line1<br>line2

→ remarkHtmlBr             Transforms html node to break MDAST with isHtmlBr=true
→ extendedHardbreakSchema  MDAST → PM node with attrs: { isHtmlBr: true }
→ toDOM                    Renders <br>
→ toMarkdown               If isHtmlBr: output HTML; else: output markdown break
```

### Data Flow: Marks

```
Input: <mark>highlighted</mark>

→ remarkHtmlMarks     Transforms separate html nodes (<mark>, text, </mark>)
                      into single mark MDAST node: { type: 'highlight', children: [...] }
→ highlightMark       MDAST → PM text with mark applied
→ toDOM               Renders <mark>highlighted</mark>
→ toMarkdown          Outputs <mark>highlighted</mark>
```

## Usage

**IMPORTANT**: This plugin has two parts that must be loaded in specific order.

```typescript
import {
  htmlElementsRemarkPlugins,
  htmlElementsSchemaPlugins
} from '../internal/plugins/html-elements';

Editor.make()
  .use(htmlElementsRemarkPlugins)  // BEFORE commonmark - transforms HTML nodes
  .use(commonmark)
  .use(htmlElementsSchemaPlugins)  // AFTER commonmark - replaces schemas
  // ... other plugins
```

### Why Two Parts?

Commonmark's `remarkPreserveEmptyLinePlugin` removes `<br>` html nodes from the MDAST.
Our remark plugins must transform `<br>` to `break` MDAST nodes BEFORE that happens.
The schema overrides must load AFTER commonmark to replace the default schemas.

## Key Interfaces

```typescript
// Extended MDAST image node (from remarkHtmlImg)
interface ExtendedImageMdastNode extends Image {
  width?: number;
  height?: number;
}

// Extended PM image attrs (from extendedImageSchema)
interface ExtendedImageNodeAttrs {
  src: string;
  alt: string;
  title: string;
  width: number | null;
  height: number | null;
}

// Extended break MDAST node (from remarkHtmlBr)
interface HtmlBreakMdastNode extends Break {
  data?: {
    isHtmlBr?: boolean;
  };
}

// Extended PM hardbreak attrs (from extendedHardbreakSchema)
interface ExtendedHardbreakNodeAttrs {
  isInline: boolean;
  isHtmlBr: boolean;
}

// Mark MDAST node (from remarkHtmlMarks)
interface MarkMdastNode {
  type: 'insert' | 'highlight' | 'kbd' | 'subscript' | 'superscript';
  children: PhrasingContent[];
}
```

## Testing

Each module has collocated tests:

| File | Tests |
|------|-------|
| `htmlParseUtils.test.ts` | Attribute extraction, edge cases |
| `remarkHtmlImg.test.ts` | MDAST transformation |
| `extendedImageSchema.test.ts` | Conditional serialization |
| `remarkHtmlBr.test.ts` | br detection and transformation |
| `extendedHardbreakSchema.test.ts` | Origin-based serialization |
| `remarkHtmlMarks.test.ts` | Mark parsing and transformation |
| `markSchemas.test.ts` | Data-driven tests for all mark schemas (highlight, insert, kbd, sub, sup) |
| `htmlElements.integration.test.tsx` | DOM rendering verification |

Run all html-elements tests:
```bash
npx vitest run src/internal/plugins/html-elements/
```

### Round-Trip Testing

Full round-trip testing (parse -> render -> serialize) is most reliably done via
Playwright in the browser. The integration tests verify DOM rendering only.

## Security

The surgical approach is inherently secure:
- Only implemented elements are parsed
- Only implemented attributes are extracted
- No raw HTML passthrough to DOM
- No sanitizer needed

## Troubleshooting

### Images not rendering with dimensions

1. Verify HTML syntax: `<img src="..." width="300">` (not `width: 300`)
2. Check plugin load order: htmlElementsPlugin must be AFTER commonmark
3. Verify dimensions are numbers (not "auto" or "100%")

### `<br>` converting to markdown

1. Check if the `<br>` was actually HTML or user typed Shift+Enter
2. Verify remarkHtmlBr is transforming correctly (isHtmlBr flag)
3. **CRITICAL**: Ensure `htmlElementsRemarkPlugins` loads BEFORE commonmark

### `<br>` tags disappearing completely

This was a critical bug fixed in Phase 1.1. The issue was that commonmark's
`remarkPreserveEmptyLinePlugin` removes `<br>` html nodes. The fix is to
split the plugin so remark plugins load BEFORE commonmark.

If you see this issue, verify the plugin load order:
```typescript
.use(htmlElementsRemarkPlugins)  // MUST be BEFORE commonmark
.use(commonmark)
.use(htmlElementsSchemaPlugins)  // MUST be AFTER commonmark
```

### Schema replacement not working

1. Ensure `htmlElementsSchemaPlugins` loads AFTER commonmark preset
2. Check for errors in browser console about duplicate schemas

### Marks not rendering

1. Check that `remarkHtmlMarks` is in `htmlElementsRemarkPlugins`
2. Verify mark schemas are in `htmlElementsSchemaPlugins`
3. Ensure HTML tags are properly matched (case-insensitive)
4. Check for unclosed tags (unclosed marks are left as HTML nodes)
