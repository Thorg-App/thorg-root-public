# Mermaid Flickering Issue - Deep Dive Research

## Summary

- **Root Cause**: Mermaid.js creates temporary DOM elements appended to `document.body` during rendering, and these elements require visibility for layout calculations (`getBBox()`, `getBoundingClientRect()`). The SVG replacement in `dangerouslySetInnerHTML` triggers a browser reflow/repaint cycle.
- **Why error states do not flicker**: Errors skip the full mermaid.render() pipeline - no temporary DOM elements are created, no SVG is generated, and the error UI is a simple static div that can render without DOM measurement.
- **Key finding**: Mermaid's render process uses `appendDivSvgG()` to create temporary containers in the DOM, calculates node sizes via DOM measurements, then cleans up - this sequence causes layout shifts.
- **Recommended solution**: Render mermaid in an offscreen container (position: absolute, visibility: hidden) BEFORE inserting into the visible DOM.

## Research Questions

1. How does mermaid.render() work internally?
2. Does mermaid create temporary DOM elements during rendering?
3. Are there known issues with mermaid causing layout shifts?
4. Is there a way to render mermaid "offscreen" without DOM side effects?
5. Why does valid SVG rendering cause flicker but error state does not?

## Findings

### 1. Mermaid's Internal Rendering Architecture

Mermaid.js requires DOM interaction for all rendering operations. The render pipeline works as follows:

1. **DOM Setup**: Creates temporary containers via `appendDivSvgG()` function
   - Creates enclosing `<div>` with unique ID
   - Appends `<svg>` child with width `100%`
   - Adds `<g>` (group) element for diagram content

2. **Layout Calculation**: Uses DOM measurement APIs extensively
   - `getBBox()` for SVG element bounding boxes
   - `getBoundingClientRect()` for element positions
   - These APIs **require elements to be in the render tree** to return valid values

3. **Security Mode Handling**:
   - Standard mode: Appends directly to specified container or `document.body`
   - Sandbox mode: Creates an iframe first, renders inside `iframe.contentDocument.body`

4. **Post-Render Cleanup**: Calls `removeTempElements()` to clean up temporary DOM nodes

**Critical insight from [GitHub Issue #4180](https://github.com/mermaid-js/mermaid/issues/4180)**: When elements are not in the render tree (hidden via `display: none` or not attached to DOM), `getBBox()` returns zeros. If these values get cached (e.g., via lodash.memoize), **all subsequent renders are corrupted** until page reload.

### 2. Why Error States Do NOT Cause Flicker

When mermaid encounters a parsing/rendering error:

1. **Parsing fails early** before any DOM manipulation begins
2. **No temporary container** is created in `document.body`
3. **No SVG generation** occurs (no `appendDivSvgG()` call)
4. **No cleanup phase** (no `removeTempElements()`)

The error case in our code (`MermaidDiagramView.tsx`) simply sets React state to display an error div - a purely virtual DOM operation with no browser reflow impact.

```typescript
// Error path - no DOM manipulation by mermaid
if (isRenderError(result)) {
  setRenderState('error');
  setErrorMessage(result.error);  // Just state update, no DOM
}
```

### 3. Why Valid SVG Causes Flicker

The valid render path involves multiple DOM operations:

1. **Mermaid creates temporary elements** in `document.body` (or iframe)
2. **DOM measurement APIs are called** triggering synchronous reflow
3. **SVG is generated** with calculated dimensions
4. **Temporary elements are removed** (another layout operation)
5. **React updates state** with new SVG content
6. **`dangerouslySetInnerHTML` replaces SVG** triggering repaint

The sequence creates a cascade:
```
document.body appendChild -> reflow -> measurement -> reflow -> removal -> reflow
    |
    v
React state update -> virtual DOM diff -> dangerouslySetInnerHTML -> repaint
```

### 4. The Scrollbar Flicker Mechanism

The page-level scrollbar flicker occurs because:

1. Mermaid's temporary container has default styles
2. Briefly, the page content height increases (temporary elements + existing content)
3. If this exceeds viewport height, scrollbar appears
4. When temporary elements are removed, scrollbar disappears
5. This happens faster than a single frame but is still perceptible as "flicker"

### 5. Offscreen Rendering Approach

[PyMdown Extensions documentation](https://facelessuser.github.io/pymdown-extensions/extras/mermaid/) demonstrates a working offscreen rendering technique:

```javascript
// Create hidden container for rendering
const temp = document.createElement("div");
temp.style.visibility = "hidden";  // NOT display:none (keeps in render tree)
temp.style.display = "display";
temp.style.padding = "0";
temp.style.margin = "0";
temp.style.lineHeight = "initial";
temp.style.fontSize = "16px";
document.body.appendChild(temp);  // Must be attached for getBBox()

// Render into hidden container
const { svg, bindFunctions } = await mermaid.render(id, code);

// Extract and use SVG
finalContainer.innerHTML = svg;
if (bindFunctions) bindFunctions(finalContainer);

// Cleanup
temp.remove();
```

**Key constraints**:
- `visibility: hidden` (NOT `display: none`) - element must remain in render tree for `getBBox()` to work
- Must be attached to `document.body` for proper dimension calculations
- Font styles must be explicit to ensure consistent measurements

## Approaches Comparison Table

| Approach | Description | Pros | Cons | Complexity | Best For |
|----------|-------------|------|------|------------|----------|
| **Offscreen Container** | Render in hidden container, then move SVG | Eliminates flicker, works with mermaid's requirements | Requires managing extra DOM element, slight overhead | Medium | Production fix |
| **Placeholder Height Reservation** | Reserve fixed height before render | Simple CSS-only, prevents layout shift | Does not address scrollbar flicker from mermaid's internals, may waste vertical space | Low | Partial mitigation |
| **Iframe Sandbox** | Use mermaid's sandbox security mode | Isolates rendering to iframe, natural containment | Iframe height sync complexity, may have styling issues | Medium-High | When security isolation is also needed |
| **Debounce + Animation Frame** | Batch SVG updates with requestAnimationFrame | Reduces render frequency | Does not eliminate root cause, only reduces perception | Low | Quick partial fix |
| **Shadow DOM Wrapper** | Wrap diagram in custom element with Shadow DOM | Style isolation, prevents cascade issues | Does not address mermaid's body manipulation | Medium | Style isolation needs |
| **Pre-calculate Dimensions** | Pre-render once to get size, reserve space, re-render | Perfect height reservation | Double render cost, complex implementation | High | When exact sizing is critical |

## Sources

- [API Render without DOM Manipulation Discussion](https://github.com/orgs/mermaid-js/discussions/3843) - Confirms mermaid requires DOM for rendering
- [Core API Deep Wiki](https://deepwiki.com/mermaid-js/mermaid/2-core-api) - Details on `appendDivSvgG()` and temporary containers
- [getBBox() Returns Zero Issue #4180](https://github.com/mermaid-js/mermaid/issues/4180) - Critical issue about hidden element measurement failures
- [Chart Not Rendering When Hidden #1846](https://github.com/mermaid-js/mermaid/issues/1846) - Confirms visibility requirement
- [mermaidAPI.ts Source](https://github.com/mermaid-js/mermaid/blob/develop/packages/mermaid/src/mermaidAPI.ts) - Reference implementation
- [PyMdown Extensions Mermaid](https://facelessuser.github.io/pymdown-extensions/extras/mermaid/) - Working offscreen render example
- [Mermaid Issue #786](https://github.com/mermaid-js/mermaid/issues/786) - DOM pollution on syntax errors
- [Optimize CLS - web.dev](https://web.dev/articles/optimize-cls) - General layout shift prevention guidance
- [GitLab Sandbox Implementation](https://gitlab.com/gitlab-org/gitlab/-/merge_requests/74414) - Production iframe approach

## Open Questions

1. **Mermaid internal caching**: Does mermaid cache layout calculations between renders? If so, could we warm the cache in an offscreen render?

2. **Container option**: The `mermaid.render(id, code, container?)` accepts an optional container parameter. Testing whether passing a hidden container works without body pollution.

3. **React 19 transitions**: Could `useTransition` or `useDeferredValue` help mask the flicker by keeping the old content visible during render?

4. **ProseMirror decoration**: Instead of NodeView, could we use a decoration that overlays a pre-rendered SVG while the actual NodeView updates?

## Recommendation

**Implement offscreen container rendering in `mermaidRenderer.ts`**:

```typescript
export async function renderDiagram(
  id: string,
  code: string
): Promise<RenderResult> {
  if (code.trim() === '') {
    return { error: 'Empty diagram code' };
  }

  try {
    const mermaid = await ensureInitialized();

    // Create offscreen container to prevent layout shift
    const offscreenContainer = document.createElement('div');
    offscreenContainer.style.cssText =
      'visibility: hidden; position: absolute; top: 0; left: 0;' +
      'padding: 0; margin: 0; width: auto; height: auto;';
    document.body.appendChild(offscreenContainer);

    try {
      const { svg } = await mermaid.render(id, code);
      return { svg };
    } finally {
      // Always cleanup the offscreen container
      offscreenContainer.remove();
    }
  } catch (err: unknown) {
    const message = err instanceof Error ? err.message
      : typeof err === 'string' ? err
      : 'Unknown rendering error';
    return { error: message };
  }
}
```

This approach:
- Uses `visibility: hidden` (not `display: none`) to keep element in render tree
- Uses `position: absolute` to remove from document flow (prevents scrollbar)
- Maintains mermaid's DOM measurement requirements
- Cleans up in `finally` block for error safety
- Does not affect error-case performance (no mermaid render occurs)

**Estimated complexity**: Low to Medium
**Estimated effectiveness**: High likelihood of eliminating scrollbar flicker
