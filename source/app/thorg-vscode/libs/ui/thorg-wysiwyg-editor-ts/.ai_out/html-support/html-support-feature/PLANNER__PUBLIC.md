# HTML Inline Element Support - Implementation Plan

## Executive Summary

This plan implements inline HTML element support for the Thorg WYSIWYG editor following the approved "surgical HTML nodes" architecture. The work is divided into 3 independent phases, each with its own IMPLEMENTATION -> IMPLEMENTATION_REVIEW cycle.

**Total Estimated Effort**: 3-4 days (1-1.5 days per phase)

---

## Phase Overview

| Phase | Elements | Priority | Complexity | Dependency |
|-------|----------|----------|------------|------------|
| 1 | `<img width height>` + `<br>` | P1 | Medium | None |
| 2 | `<ins>`, `<u>`, `<mark>`, `<kbd>` | P2 | Medium | Shared utils from Phase 1 |
| 3 | `<sub>`, `<sup>` | P3 | Low | Builds on Phase 2 pattern |

---

# Phase 1: Image with Dimensions + Line Break

## Overview

Implement support for `<img>` tags with width/height attributes and `<br>` line breaks. These are Priority 1 elements that provide immediate user value for image sizing (most requested feature) and explicit line breaks.

### Key Decisions (from Architecture)

1. **Extend existing `image` node** - Not a separate `htmlImg` node
2. **`<br>` tracks origin** - Uses `isHtmlBr` attribute to round-trip correctly
3. **Conditional serialization** - Images with dimensions serialize to HTML; without to markdown

---

## Tasks

### Task 1.1: Create Shared HTML Parsing Utilities

**Description**: Create the `htmlParseUtils.ts` module with regex-based attribute extraction for `<img>` tags. This utility will be reused in later phases.

**Files**:
- `src/plugins/html-elements/shared/htmlParseUtils.ts` (new)
- `src/plugins/html-elements/shared/htmlParseUtils.test.ts` (new)
- `src/plugins/html-elements/shared/index.ts` (new)

**Key Functions**:
```typescript
interface ImgAttributes {
  src: string;
  alt?: string;
  title?: string;
  width?: number;
  height?: number;
}

function parseImgTag(html: string): ImgAttributes | null;
function isImgTag(html: string): boolean;
```

**Dependencies**: None (first task)

**Notes**:
- Use regex, NOT a full HTML parser (KISS)
- Handle self-closing (`<img />`) and void (`<img>`) forms
- Handle single and double quotes for attributes
- Handle missing attributes gracefully

---

### Task 1.2: Create remarkHtmlImg Remark Plugin

**Description**: Create the remark plugin that transforms MDAST `html` nodes containing `<img>` tags into `image` MDAST nodes with extended properties (width, height).

**Files**:
- `src/plugins/html-elements/img/remarkHtmlImg.ts` (new)
- `src/plugins/html-elements/img/remarkHtmlImg.test.ts` (new)
- `src/plugins/html-elements/img/index.ts` (new)

**Pattern Reference**: Follow `src/plugins/wiki-link/remarkWikiLink.ts` pattern

**Key Behavior**:
- Visit MDAST `html` nodes
- Check if content is an `<img>` tag using `isImgTag()`
- Parse attributes using `parseImgTag()`
- Replace with `image` type node with extended properties: `{ type: 'image', url, alt, title, width, height }`

**Dependencies**: Task 1.1

---

### Task 1.3: Create Extended Image Node Schema

**Description**: Create a replacement `image` node schema that adds `width` and `height` attributes and conditional serialization logic.

**Files**:
- `src/plugins/html-elements/img/imgNodeExtension.ts` (new)
- `src/plugins/html-elements/img/imgNodeExtension.test.ts` (new)

**Key Implementation Points**:

1. **Schema Replacement**: Use `$nodeSchema('image', ...)` to replace commonmark's image node
2. **Extended Attributes**: Add `width: { default: null }` and `height: { default: null }`
3. **parseMarkdown**: Read `node.width` and `node.height` from MDAST (set by remarkHtmlImg)
4. **toMarkdown**: Conditional output:
   - If width OR height present: Serialize to HTML `<img src="..." width="..." />`
   - Otherwise: Serialize to standard MDAST `image` node (becomes `![alt](url)`)
5. **toDOM/parseDOM**: Include width/height in DOM attributes

**Dependencies**: Task 1.2

**Note**: Must be loaded AFTER `commonmark` preset to override the default image schema.

---

### Task 1.4: Create remarkHtmlBr Remark Plugin

**Description**: Create the remark plugin that transforms MDAST `html` nodes containing `<br>` into `break` MDAST nodes with origin tracking.

**Files**:
- `src/plugins/html-elements/br/remarkHtmlBr.ts` (new)
- `src/plugins/html-elements/br/remarkHtmlBr.test.ts` (new)
- `src/plugins/html-elements/br/index.ts` (new)

**Key Behavior**:
- Visit MDAST `html` nodes
- Match `<br>` or `<br />` or `<br/>` patterns (case-insensitive)
- Replace with `break` MDAST node with `data: { isHtmlBr: true }`

**Dependencies**: None (parallel with 1.2/1.3)

---

### Task 1.5: Create Hard Break Serialization Override

**Description**: Override the hardbreak node's `toMarkdown` to respect the `isHtmlBr` flag and serialize to `<br>` when appropriate.

**Files**:
- `src/plugins/html-elements/br/brSerializationOverride.ts` (new)
- `src/plugins/html-elements/br/brSerializationOverride.test.ts` (new)

**Key Implementation Points**:

1. **Schema Replacement**: Use `$nodeSchema('hardbreak', ...)` to replace commonmark's hardbreak
2. **Extended Attribute**: Add `isHtmlBr: { default: false }`
3. **parseMarkdown**: Check for `node.data?.isHtmlBr` flag from remarkHtmlBr
4. **toMarkdown**: Conditional output:
   - If `isHtmlBr === true`: Serialize to `{ type: 'html', value: '<br>' }`
   - Otherwise: Keep existing behavior (MDAST `break` node)

**Dependencies**: Task 1.4

---

### Task 1.6: Create Phase 1 Plugin Entry Point

**Description**: Create the main plugin entry point that combines all Phase 1 components with proper loading order.

**Files**:
- `src/plugins/html-elements/index.ts` (new)
- `src/plugins/html-elements/CLAUDE.md` (new, feature documentation)

**Plugin Loading Order** (critical):
```typescript
export const htmlElementsPlugin = [
  remarkHtmlImg,      // Transform <img> html nodes to image MDAST
  remarkHtmlBr,       // Transform <br> html nodes to break MDAST
  extendedImageSchema, // Replace image schema (AFTER commonmark)
  brSerializationOverride, // Replace hardbreak schema (AFTER commonmark)
].flat();
```

**Dependencies**: Tasks 1.3, 1.5

---

### Task 1.7: Integrate Plugin into Editor

**Description**: Register the html-elements plugin in the main editor setup.

**Files**:
- `src/components/ThorgMarkdownEditor.tsx` (modify)
- `src/plugins/wikiFeaturePlugins.ts` (modify if needed for feature toggling)

**Key Changes**:
- Import `htmlElementsPlugin` from `../plugins/html-elements`
- Add to editor chain AFTER `commonmark` but before other custom plugins
- Document loading order in CLAUDE.md

**Dependencies**: Task 1.6

---

### Task 1.8: Visual Verification with Playwright MCP

**Description**: Use the existing Playwright MCP tools to visually verify Phase 1 implementation. This is NOT a new test infrastructure - instead, implementors and reviewers use Playwright MCP directly during development and review.

**Verification Steps** (performed manually via Playwright MCP):
1. Navigate to dev bootstrap (`npm run dev`)
2. Load markdown with `<img src="..." width="300">` into the VSCode emulator panel
3. Take screenshot to verify image renders with constrained width
4. Export markdown and verify HTML format preserved
5. Repeat for `<br>` elements

**No New Files**: This task uses existing MCP-based Playwright tools.

**Dependencies**: Task 1.7

**Note**: Automated visual regression tests may be added in a future iteration if needed. For now, manual verification via Playwright MCP is sufficient (80/20 rule).

---

## Acceptance Criteria

### AC-1.1: Image with dimensions renders correctly

**Test**: Load markdown containing `<img src="photo.jpg" width="300">` into editor
**Input**: `<img src="photo.jpg" width="300" alt="A photo">`
**Expected**:
- Image renders in editor
- Image has `width="300"` in DOM
- Visual appearance shows constrained width

### AC-1.2: Image with dimensions round-trips to HTML

**Test**: Load HTML image, get markdown back
**Input**: `<img src="x.jpg" width="200" height="100">`
**Expected Output**: `<img src="x.jpg" alt="" width="200" height="100" />`

### AC-1.3: Standard markdown images still work

**Test**: Load standard markdown image
**Input**: `![Alt text](image.png)`
**Expected**:
- Image renders correctly
- Round-trips to `![Alt text](image.png)` (NOT HTML)

### AC-1.4: Mixed content preserves formats

**Test**: Load document with both image types
**Input**:
```markdown
![Normal](a.png)

<img src="sized.jpg" width="150">
```
**Expected**: Each serializes to its original format

### AC-1.5: Line break `<br>` renders correctly

**Test**: Load markdown containing `<br>`
**Input**: `line1<br>line2`
**Expected**: Renders as two lines (visual line break)

### AC-1.6: Line break `<br>` round-trips to HTML

**Test**: Load `<br>` and export
**Input**: `line1<br>line2`
**Expected Output**: `line1<br>line2` (NOT markdown hard break syntax)

### AC-1.7: Shift+Enter hard breaks remain unchanged

**Test**: Type text, press Shift+Enter, type more
**Input**: User types "hello" + Shift+Enter + "world"
**Expected Output**: Standard markdown hard break (trailing spaces or `\` depending on config)

---

## Visual Verification Checklist (Playwright MCP)

Use Playwright MCP tools (`mcp__playwright__browser_navigate`, `mcp__playwright__browser_snapshot`, `mcp__playwright__browser_take_screenshot`) to verify:

### Image Verification
1. Load `<img src="test.jpg" width="200">` - verify image shows constrained width
2. Load `![alt](test.jpg)` - verify standard markdown image works
3. Export both - verify HTML stays HTML, markdown stays markdown

### Line Break Verification
1. Load `line1<br>line2` - verify two lines visible
2. Export - verify `<br>` preserved (not converted to markdown hard break)
3. Type text and use Shift+Enter - verify standard hard break works

---

## Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Schema replacement doesn't work as expected | Test with minimal Milkdown setup first; have fallback plan of separate `htmlImg` node |
| `<img>` regex doesn't handle edge cases | Use comprehensive test suite; limit to supported subset, not all HTML |
| `isHtmlBr` flag doesn't survive MDAST transform | Test round-trip carefully; may need to use `data` property of MDAST node |
| Plugin load order issues | Document order clearly; add runtime assertions if feasible |

---

# Phase 2: Text Formatting Marks

## Overview

Implement support for text formatting HTML elements that wrap text content: `<ins>`, `<u>`, `<mark>`, `<kbd>`. These are implemented as ProseMirror **marks** (like bold/italic) rather than nodes.

### Key Decisions (from Architecture)

1. **Use marks, not nodes** - These elements wrap text; marks allow composition and cursor movement
2. **Single remark plugin** - All mark elements share parsing logic with a tag map
3. **`<ins>` and `<u>` both map to underline** - Same visual result, same mark type

---

## Tasks

### Task 2.0: Spike - Mark Parsing Complexity Investigation

**Description**: Before implementing full mark support, investigate the MDAST structure for HTML mark elements and prototype the parsing approach. This spike addresses complexity concerns around mark parsing.

**Investigation Goals**:
1. Determine MDAST structure: Is `<mark>text</mark>` a single `html` node or split across multiple nodes?
2. Prototype parsing for simple non-nested case
3. Document findings and refine Phase 2 approach if needed

**Procedure**:
1. Create a minimal test file that logs MDAST structure for `<mark>hello</mark>`
2. Test with nested content: `<mark>hello **bold** world</mark>`
3. Test with nested marks: `<mark>outer <ins>inner</ins> text</mark>`
4. Document findings in `src/plugins/html-elements/marks/SPIKE_FINDINGS.md`

**Possible Outcomes**:
- **Simple**: Single `html` node contains full tag - proceed with original plan
- **Complex**: Content is split/nested - adjust Phase 2 to start with non-nested marks only (80/20)

**Dependencies**: Phase 1 complete

**Timebox**: 2-4 hours

---

### Task 2.1: Create remarkHtmlMarks Remark Plugin

**Description**: Create a single remark plugin that handles all mark-type HTML elements using a configurable tag map. **Implementation approach may be refined based on Task 2.0 spike findings.**

**Files**:
- `src/plugins/html-elements/marks/remarkHtmlMarks.ts` (new)
- `src/plugins/html-elements/marks/remarkHtmlMarks.test.ts` (new)

**Tag Map**:
```typescript
const HTML_MARK_TAGS = {
  'ins': 'insert',      // MDAST mark type
  'u': 'insert',        // Same mark as <ins>
  'mark': 'highlight',
  'kbd': 'kbd',
} as const;
```

**Key Behavior**:
- Visit MDAST `html` nodes
- Match opening tags like `<mark>`, `<ins>`, etc.
- Find matching closing tag
- Transform content between tags into custom MDAST node: `{ type: 'highlight', children: [...] }`
- Handle nested marks (recursive processing)

**Pattern Note**: Unlike wiki-links (atomic nodes), marks need to capture CONTENT between tags.

**Dependencies**: Phase 1 complete (uses shared utilities pattern)

---

### Task 2.2: Create Insert Mark Schema

**Description**: Create the `$mark` schema for underline/insert formatting.

**Files**:
- `src/plugins/html-elements/marks/insertMark.ts` (new)
- `src/plugins/html-elements/marks/insertMark.test.ts` (new)

**Implementation**:
```typescript
export const insertMark = $mark('insert', () => ({
  parseDOM: [
    { tag: 'ins' },
    { tag: 'u' },
    { style: 'text-decoration=underline' },
  ],
  toDOM: () => ['ins', 0],  // Always serialize to <ins>
  parseMarkdown: {
    match: (node) => node.type === 'insert',
    runner: (state, node, type) => {
      state.openMark(type);
      state.next(node.children);
      state.closeMark(type);
    },
  },
  toMarkdown: {
    match: (mark) => mark.type.name === 'insert',
    runner: (state, mark) => {
      // Wrap content in <ins>...</ins>
      state.withMark(mark, 'ins');
    },
  },
}));
```

**CSS**: Add `.ProseMirror ins { text-decoration: underline; }` to `src/plugins/html-elements/htmlElements.css` (or use browser defaults).

**Dependencies**: Task 2.1

---

### Task 2.3: Create Highlight Mark Schema

**Description**: Create the `$mark` schema for highlighted text.

**Files**:
- `src/plugins/html-elements/marks/highlightMark.ts` (new)
- `src/plugins/html-elements/marks/highlightMark.test.ts` (new)

**Implementation**: Similar pattern to insertMark, serializing to `<mark>`.

**CSS**: Add `.ProseMirror mark { background-color: yellow; }` to `src/plugins/html-elements/htmlElements.css` (or CSS variable for theming).

**Dependencies**: Task 2.1

---

### Task 2.4: Create Kbd Mark Schema

**Description**: Create the `$mark` schema for keyboard key styling.

**Files**:
- `src/plugins/html-elements/marks/kbdMark.ts` (new)
- `src/plugins/html-elements/marks/kbdMark.test.ts` (new)

**CSS**: Style `kbd` in `src/plugins/html-elements/htmlElements.css` with typical keyboard key appearance (border, background, monospace font).

**Dependencies**: Task 2.1

---

### Task 2.5: Create Marks Index and Integrate

**Description**: Create the marks module index and integrate into html-elements plugin.

**Files**:
- `src/plugins/html-elements/marks/index.ts` (new)
- `src/plugins/html-elements/index.ts` (modify)

**Plugin Loading Order**:
```typescript
// Add to htmlElementsPlugin
export const htmlElementsPlugin = [
  // Phase 1
  remarkHtmlImg,
  remarkHtmlBr,
  extendedImageSchema,
  brSerializationOverride,
  // Phase 2
  remarkHtmlMarks,
  insertMark,
  highlightMark,
  kbdMark,
].flat();
```

**Dependencies**: Tasks 2.2, 2.3, 2.4

---

### Task 2.6: Visual Verification for Phase 2

**Description**: Use Playwright MCP tools to visually verify Phase 2 mark implementation.

**Verification Steps** (performed via Playwright MCP):
1. Navigate to dev bootstrap (`npm run dev`)
2. Load markdown with `<mark>highlighted</mark>` - verify highlight styling
3. Load markdown with `<ins>underlined</ins>` - verify underline styling
4. Load markdown with `<kbd>Ctrl</kbd>` - verify keyboard key styling
5. Test nested marks: `<mark><ins>both</ins></mark>` - verify composition
6. Export and verify HTML preserved

**No New Files**: Uses existing MCP-based Playwright tools.

**Dependencies**: Task 2.5

---

## Acceptance Criteria

### AC-2.1: `<ins>` text renders with underline

**Test**: Load `<ins>text</ins>`
**Expected**: Text displays with underline styling

### AC-2.2: `<u>` text renders with underline (same as ins)

**Test**: Load `<u>text</u>`
**Expected**: Text displays with underline styling

### AC-2.3: `<mark>` text renders with highlight

**Test**: Load `<mark>highlighted</mark>`
**Expected**: Text displays with highlight background (yellow or themed)

### AC-2.4: `<kbd>` text renders with keyboard styling

**Test**: Load `Press <kbd>Ctrl</kbd>+<kbd>C</kbd>`
**Expected**: "Ctrl" and "C" render with keyboard key styling

### AC-2.5: Marks can be composed (nested)

**Test**: Load `<mark><ins>both styles</ins></mark>`
**Expected**: Text has BOTH underline AND highlight

### AC-2.6: Marks round-trip correctly

**Test**: Load `<mark>text</mark>`, export
**Expected Output**: `<mark>text</mark>` (HTML preserved)

### AC-2.7: Existing markdown formatting unaffected

**Test**: Load `**bold** and *italic*`
**Expected**: Normal markdown formatting works; round-trips to markdown

---

## Visual Verification Checklist (Playwright MCP)

Use Playwright MCP tools to verify:

### Mark Verification
1. Load `<mark>highlighted</mark>` - verify yellow/themed highlight
2. Load `<ins>underlined</ins>` and `<u>underlined</u>` - verify underline
3. Load `Press <kbd>Ctrl</kbd>+<kbd>C</kbd>` - verify keyboard styling
4. Load `<mark><ins>both</ins></mark>` - verify composition (both styles)
5. Export all - verify HTML preserved

### Regression Check
1. Load `**bold** and *italic*` - verify markdown formatting still works
2. Export - verify markdown formatting round-trips correctly

---

## Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Mark parsing conflicts with existing marks | Test composition with bold/italic thoroughly |
| Nested HTML tags complex to parse | Task 2.0 spike investigates this; start with non-nested if complex (80/20) |
| `toMarkdown` for marks may not output HTML | Study how existing marks serialize; may need custom remark-stringify handler |

---

# Phase 3: Subscript and Superscript

## Overview

Implement support for `<sub>` and `<sup>` elements. This phase follows the exact pattern established in Phase 2.

### Key Decisions (from Architecture)

1. **Use marks** - Same pattern as Phase 2
2. **Extend existing remarkHtmlMarks** - Add entries to tag map
3. **Lowest complexity** - Just adding two more marks to established pattern

---

## Tasks

### Task 3.1: Add Sub/Sup to remarkHtmlMarks

**Description**: Extend the tag map in remarkHtmlMarks to include `sub` and `sup`.

**Files**:
- `src/plugins/html-elements/marks/remarkHtmlMarks.ts` (modify)
- `src/plugins/html-elements/marks/remarkHtmlMarks.test.ts` (add tests)

**Tag Map Update**:
```typescript
const HTML_MARK_TAGS = {
  'ins': 'insert',
  'u': 'insert',
  'mark': 'highlight',
  'kbd': 'kbd',
  'sub': 'subscript',    // NEW
  'sup': 'superscript',  // NEW
} as const;
```

**Dependencies**: Phase 2 complete

---

### Task 3.2: Create Subscript Mark Schema

**Description**: Create the `$mark` schema for subscript.

**Files**:
- `src/plugins/html-elements/marks/subMark.ts` (new)
- `src/plugins/html-elements/marks/subMark.test.ts` (new)

**CSS**: `.ProseMirror sub { vertical-align: sub; font-size: 0.8em; }`

**Dependencies**: Task 3.1

---

### Task 3.3: Create Superscript Mark Schema

**Description**: Create the `$mark` schema for superscript.

**Files**:
- `src/plugins/html-elements/marks/supMark.ts` (new)
- `src/plugins/html-elements/marks/supMark.test.ts` (new)

**CSS**: `.ProseMirror sup { vertical-align: super; font-size: 0.8em; }`

**Dependencies**: Task 3.1

---

### Task 3.4: Integrate Sub/Sup Marks

**Description**: Add sub/sup marks to html-elements plugin.

**Files**:
- `src/plugins/html-elements/marks/index.ts` (modify)
- `src/plugins/html-elements/index.ts` (modify)

**Dependencies**: Tasks 3.2, 3.3

---

### Task 3.5: Visual Verification for Phase 3

**Description**: Use Playwright MCP tools to visually verify Phase 3 sub/sup implementation.

**Verification Steps** (performed via Playwright MCP):
1. Navigate to dev bootstrap (`npm run dev`)
2. Load `H<sub>2</sub>O` - verify subscript positioning
3. Load `10<sup>3</sup>` - verify superscript positioning
4. Test composition: `H<sub><strong>2</strong></sub>O` - verify bold subscript
5. Export and verify HTML preserved

**No New Files**: Uses existing MCP-based Playwright tools.

**Dependencies**: Task 3.4

---

### Task 3.6: Final Documentation Update

**Description**: Update all documentation to reflect complete feature.

**Files**:
- `src/plugins/html-elements/CLAUDE.md` (update)
- `doc/external/html-elements.md` (new, if needed)
- `CLAUDE.md` (update if needed)

**Dependencies**: Task 3.4

---

## Acceptance Criteria

### AC-3.1: Subscript renders correctly

**Test**: Load `H<sub>2</sub>O`
**Expected**: "2" renders as subscript (lower, smaller)

### AC-3.2: Superscript renders correctly

**Test**: Load `10<sup>3</sup>`
**Expected**: "3" renders as superscript (higher, smaller)

### AC-3.3: Sub/Sup round-trip correctly

**Test**: Load `H<sub>2</sub>O`, export
**Expected Output**: `H<sub>2</sub>O`

### AC-3.4: Sub/Sup compose with other marks

**Test**: Load `H<sub><strong>2</strong></sub>O`
**Expected**: "2" is both bold and subscript

---

## Visual Verification Checklist (Playwright MCP)

Use Playwright MCP tools to verify:

### Sub/Sup Verification
1. Load `H<sub>2</sub>O` - verify "2" is lower and smaller
2. Load `10<sup>3</sup>` - verify "3" is higher and smaller
3. Load `H<sub><strong>2</strong></sub>O` - verify bold subscript
4. Export all - verify HTML preserved

---

## Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Sub/sup conflict with other vertical positioning | Test with marks that might affect layout |
| Font size inheritance issues | Use relative sizing (em) not absolute |

---

# Cross-Phase Considerations

## File Structure (Final)

```
src/plugins/html-elements/
  index.ts                      # Main plugin entry point
  htmlElements.css              # CSS styles for all HTML elements (marks)
  CLAUDE.md                     # Feature documentation

  shared/
    index.ts
    htmlParseUtils.ts           # HTML tag parsing utilities
    htmlParseUtils.test.ts

  img/
    index.ts
    remarkHtmlImg.ts            # <img> MDAST transformation
    remarkHtmlImg.test.ts
    imgNodeExtension.ts         # Extended image schema
    imgNodeExtension.test.ts

  br/
    index.ts
    remarkHtmlBr.ts             # <br> MDAST transformation
    remarkHtmlBr.test.ts
    brSerializationOverride.ts  # Hardbreak schema override
    brSerializationOverride.test.ts

  marks/
    index.ts
    remarkHtmlMarks.ts          # All marks MDAST transformation
    remarkHtmlMarks.test.ts
    insertMark.ts               # <ins>/<u> mark
    insertMark.test.ts
    highlightMark.ts            # <mark> mark
    highlightMark.test.ts
    kbdMark.ts                  # <kbd> mark
    kbdMark.test.ts
    subMark.ts                  # <sub> mark
    subMark.test.ts
    supMark.ts                  # <sup> mark
    supMark.test.ts
```

## Testing Strategy Summary

| Test Type | Location | Purpose |
|-----------|----------|---------|
| Unit tests | `*.test.ts` next to source | Logic verification, round-trip |
| Visual verification | Playwright MCP (manual) | Rendering verification during development/review |

**Note**: Visual verification uses the existing Playwright MCP tools directly rather than creating new test infrastructure. This follows the 80/20 principle - manual verification is sufficient for initial implementation. Automated visual regression tests can be added later if the feature proves stable and valuable.

## Security Note

The surgical approach is inherently secure:
- Only implemented elements are parsed
- Only implemented attributes are extracted
- No raw HTML passthrough
- No sanitizer needed

---

# Appendix: Quick Reference

## Existing Patterns to Follow

| Pattern | Reference File |
|---------|----------------|
| Remark plugin (text splitting) | `src/plugins/wiki-link/remarkWikiLink.ts` |
| Remark plugin (node replacement) | `src/plugins/mermaid/remarkMermaid.ts` |
| Node schema | `src/plugins/wiki-link/wikiLinkNode.ts` |
| Plugin index | `src/plugins/mermaid/index.ts` |
| Unit tests | `src/plugins/wiki-link/remarkWikiLink.test.ts` |

## Key Milkdown APIs

```typescript
// Node schema
$nodeSchema('image', (ctx) => ({ ... }))

// Mark schema
$mark('highlight', () => ({ ... }))

// Remark plugin
$remark('remarkHtmlImg', () => () => (tree: Root) => { ... })
```

## Imports

```typescript
import { $remark, $nodeSchema, $mark } from '@milkdown/utils';
import { visit } from 'unist-util-visit';
import type { Root, Html, Parent } from 'mdast';
```
