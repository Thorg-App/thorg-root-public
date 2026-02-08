# Planner Private Notes: Icon Core Content Sizing

## Reasoning Process

### Initial Analysis

The problem is well-defined: an icon with a badge appears too small when sized for inline text because the badge (decorative element) consumes part of the bounding box.

I analyzed the SVG geometry carefully:
- viewBox: 24x24
- Papers content: y=2 to y=18 (16 units) - this is the "meat" of the icon
- Badge: cy=19, r=4 means it spans y=15 to y=23
- The badge overlaps with papers slightly (y=15-18) but extends below (y=18-23)

This gave me the typography analogy: x-height vs descender.

### Solution Options Considered

I explored multiple approaches:

1. **ViewBox manipulation**: Change viewBox to focus on papers, let badge overflow
   - Rejected: Would change coordinate system, complicate maintenance

2. **Transform scale**: CSS scale to enlarge
   - Rejected: Blurry rendering, hit target issues

3. **Wrapper component**: New component that handles the scaling
   - Rejected: Over-engineering for single use case (YAGNI)

4. **Asymmetric SVG dimensions**: Different width/height than viewBox
   - Selected: Simple, CSS handles overflow naturally

5. **CSS-only with fixed dimensions**: Just change CSS classes
   - Rejected: Need to actually calculate dimensions based on requested size

### Key Insight

The simplest approach is to let the SVG render larger than the specified "size" but use CSS to:
1. Allow overflow to be visible
2. Align properly with text baseline

The calculation is straightforward:
- User wants `size=14` (meaning papers should be ~14px)
- Papers occupy 16 out of 24 viewBox units
- Scale factor = 14/16 = 0.875
- Actual SVG size = 24 * 0.875 = 21px
- This gives papers ~14px and badge extends below

Wait, I need to reconsider. If we scale the entire SVG, the badge also scales. The user's intent is that papers = 14px. Let me recalculate:

- Papers height in viewBox units = 16 (y=2 to y=18)
- If papers should be 14px: scale = 14/16 = 0.875
- SVG actual height = 24 * 0.875 = 21px
- Badge would then be: 4 * 2 * 0.875 = 7px diameter, positioned proportionally

Actually, this means the badge also gets smaller, which isn't ideal. But it's still proportionally correct relative to the papers.

Alternative: Keep viewBox but render SVG at larger size and use negative margins/positioning.

Actually, the simplest approach is:
1. Scale based on core content (papers = 14px when size=14)
2. Let the badge scale proportionally (it's still readable at 7px diameter)
3. Use CSS to handle alignment

This is what I've proposed in the plan.

### Layer Decision

Where to put the logic was a key decision:
- `IconBaseProps` (types.ts): Would affect all icons, too invasive
- `PapersOverlaidOnEachOtherHasNumber`: Knows its own geometry but is "internal" - shouldn't have semantic knowledge
- `WikiLinkHasMultipleTargetNotesIcon`: Right level - it's the semantic wrapper that knows the use case

The internal icon just needs to support asymmetric sizing (optional height prop). The semantic icon does the calculation.

### Alignment Complexity

Vertical alignment for inline SVGs with "descenders" is tricky. Options:
- `vertical-align: baseline` - aligns bottom of SVG with text baseline
- `vertical-align: middle` - centers SVG with text
- `vertical-align: text-bottom` - aligns with descenders of text
- Custom offset with negative margin-top

The current CSS has `vertical-align: middle`. This might need adjustment after seeing it in context.

### Concerns and Mitigations

1. **Will the badge be readable at small sizes?**
   - At size=14, badge diameter is ~5-6px. Should be readable.
   - If not, could be addressed separately by increasing badge relative size.

2. **Will this break anything?**
   - Searched for usages - only WikiLinkHasMultipleTargetNotesIcon uses PapersOverlaidOnEachOtherHasNumber
   - WikiLinkHasMultipleTargetNotesIcon is only used in WikiLinkView
   - Low risk

3. **Is this pattern reusable?**
   - Yes, the approach is documented and could be extracted to a utility if needed
   - For now, keeping it simple in the semantic icon

### Future Considerations

If more icons need this pattern:
1. Create a `IconWithDescender` wrapper or utility
2. Define a standard interface for icon geometry metadata
3. Consider adding geometry constants to internal icons

But for now, YAGNI - just solve the current problem simply.

## Notes for Implementation

The implementer should:
1. Start with Phase 1 - minimal changes to internal icon
2. Test thoroughly in Phase 2 - the calculations need to be verified visually
3. Take screenshots in Phase 3 to confirm the fix works
4. Keep the documentation concise

## Open Items I Didn't Fully Resolve

1. **Exact vertical alignment** - needs visual testing to determine the right value
2. **Whether to use integer or float pixels** - browsers handle fractional pixels, but could round for cleaner rendering
3. **Hit target for the badge** - need to verify it's still clickable after alignment changes
