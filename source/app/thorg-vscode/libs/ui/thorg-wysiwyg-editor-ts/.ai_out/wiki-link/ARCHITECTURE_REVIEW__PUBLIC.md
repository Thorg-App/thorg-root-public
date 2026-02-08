# Architecture Review: Wiki Link Feature

## Overall Assessment

**APPROVED WITH CONDITIONS**

The architecture design is sound, well-structured, and appropriately follows the 80/20 principle. It maintains clean boundaries between UI and business logic, respects the existing controlled-component pattern, and defers appropriately complex decisions to spikes.

---

## Strengths

1. **Clean Interface Design**: The `WikiLinkResolver` interface is minimal and sufficient. Three methods (`getTitle`, `searchNotes`, `getContent`) cover all async needs without over-specifying implementation details.

2. **Proper Separation of Concerns**: The design correctly keeps the library as "purely UI" - navigation handling, caching, and data fetching are explicitly delegated to consumers. This aligns perfectly with the existing `inMarkdown`/`onUserEdit` pattern.

3. **Plugin Composition Pattern**: The approach of bundling wiki-link functionality as a single `wikiLinkPlugin` array that can be conditionally loaded via `.use()` is idiomatic Milkdown and maintains the existing architecture.

4. **Graceful Degradation**: If `wikiLinkResolver` is undefined, the plugin simply isn't loaded, keeping the editor functional as a basic markdown editor. This is the right approach.

5. **Configuration Flexibility**: Per-editor configuration via props (not global singleton) correctly supports different conventions in the same application.

6. **Appropriate Scope Deferral**: Heading anchors (`#heading`), editable transclusion, and vim-style navigation are correctly identified as future iterations, not V1 scope.

7. **Data Flow Diagrams**: The parse/serialize and async resolution flows are clearly documented and correct.

---

## Critical Issues (MUST Address Before Implementation)

### 1. Missing Context Passing Mechanism for NodeViews

**Issue**: The architecture mentions "NodeViews receive context via React context provider" (Key Decision #6) but doesn't specify how the `WikiLinkResolver` and `onWikiLinkClick` callback reach the NodeView components.

**Impact**: NodeViews in Milkdown are created via `$view` which doesn't naturally receive React props. Without a clear mechanism, implementation will hit a wall.

**Required Clarification**: Document explicitly how context flows from `ThorgMarkdownEditor` props to `WikiLinkView` and `TransclusionView`. Options:
- React Context wrapping `MilkdownProvider`
- Milkdown's `$ctx` slices (partially shown but not connected to NodeViews)
- useNodeViewFactory closure capturing resolved values

**Recommendation**: Use React Context at the `MilkdownProvider` level. This is cleaner than Milkdown's internal context for React components.

### 2. Transclusion Recursion Strategy Incomplete

**Issue**: The design mentions depth tracking and max recursion (3-5 levels) but doesn't specify:
- How depth is tracked (node attribute? React context counter?)
- What renders when max depth is reached
- Whether circular reference detection is needed

**Impact**: Without this, implementation may create infinite loops or inconsistent behavior.

**Required**: Add brief specification:
- Track depth via React context counter in `TransclusionView`
- At max depth, render a non-expanding indicator: `"[Transclusion limit reached: target-name]"`
- Circular detection is deferred (max depth is sufficient protection for V1)

---

## Suggestions (Non-Blocking)

### 1. Autocomplete Debounce Ownership

The interface comment says "plugin provides 200ms debounce" but also says consumer handles debouncing "if needed". Clarify that the plugin provides baseline debounce, so consumers don't need to re-implement.

### 2. Error Handling in Open Items

Open item #7 asks "What happens if resolver throws?" The answer should be documented now since it affects NodeView implementation:
- **Recommended**: Catch errors in NodeView, render with target text + error indicator class. Never crash the editor.

### 3. `exists` Parameter in `onWikiLinkClick`

The signature is `onWikiLinkClick?: (target: string, exists: boolean) => void`. The `exists` boolean comes from the async `getTitle` result (null = doesn't exist). This is fine, but consider whether consumers might need more context (e.g., the alias if present). For V1, target + exists is sufficient.

### 4. Remark Plugin Order

The plugin composition shows `remarkWikiLink` and `remarkTransclusion` separately. Since both operate on text nodes with different regex patterns, ensure they can coexist without interference. The current design handles this correctly (non-overlapping patterns: `[[x]]` vs `![[x]]`).

---

## Missing Considerations

### 1. Escape Sequence Handling

What happens with `\[[not-a-link]]`? Standard markdown convention is backslash escaping. The research mentioned this concern but the architecture doesn't address it.

**Recommendation**: For V1, document that escaped brackets are not supported. Add to future scope. The simple regex approach will not handle this edge case correctly.

### 2. Loading State Visual Specification

The design says "render with loading state" but doesn't specify what this looks like. This is minor but should be documented:
- **Recommendation**: Render target text with a subtle loading indicator (CSS class `wiki-link--loading` with opacity or shimmer).

### 3. Broken Link Affordance

Requirement says "Broken links show 'create note' affordance". The architecture has styling + click event, but the "create" affordance (visual indicator that clicking will create) isn't specified.

**Recommendation**: Define that broken links get `wiki-link--broken` class, and the click handler receives `exists: false`. The visual affordance (icon, tooltip, etc.) is CSS/styling concern, not architecture. Document this decision.

---

## Questions for Architect

1. **Empty search results**: Should `searchNotes` returning `[]` close the dropdown, or keep it open showing "No results"? (Implementation detail, but worth deciding before spike.)

2. **Partial input handling**: When user types `[[abc` and then backspaces to `[[a`, should the autocomplete re-query? (Assumed yes, just confirming.)

3. **Transclusion content format**: `getContent` returns markdown. Should the `TransclusionView` re-parse this through Milkdown, or use a lighter-weight renderer? Using full Milkdown enables nested wiki-links in transcluded content, but adds complexity.

---

## Verdict

### APPROVED WITH CONDITIONS

**Conditions for approval:**

1. **Document context passing mechanism** for NodeViews (Issue #1). A 2-3 sentence addition specifying React Context at `MilkdownProvider` level is sufficient.

2. **Specify transclusion depth tracking** (Issue #2). Add to the "Key Design Decisions" or "Open Items" with concrete approach.

Once these two items are addressed, the architecture is ready for detailed planning and implementation spikes.

---

## Summary

The architecture is well-designed and follows the project's core principles (80/20, SRP, library-as-UI). The interface design is clean, the plugin structure is idiomatic, and scope is appropriately constrained for V1. The two blocking items are documentation gaps rather than fundamental design flaws. With minor additions, this design provides a solid foundation for implementation.
