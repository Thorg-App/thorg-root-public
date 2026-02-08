# Mermaid Plan Review - Private Notes

## Review Process

### Initial Review
Reviewed the following files:
- `PLAN.md` - Main implementation plan
- `PLANNER__PUBLIC.md` - Planning context
- Existing plugin implementations for pattern reference:
  - `/src/plugins/standard-transclusion/` - Most relevant for block-level rendering
  - `/src/plugins/wiki-link/` - Pattern for inline nodes
  - `/src/plugins/wikiFeaturePlugins.ts` - Plugin ordering/factory pattern
  - `/src/components/ThorgMarkdownEditor.tsx` - Integration point

### Convergence Check
Verified PLANNER's iteration response addressed all feedback points.

## Technical Analysis

### MDAST Code Block Structure

Verified that commonmark/GFM parses fenced code blocks as:
```
{
  type: 'code',
  lang: 'mermaid',
  value: 'graph TD\n  A --> B'
}
```

This is fundamentally different from how wiki-links work (embedded in text). The plan's initial description was incorrect but has been corrected.

### Node Schema Considerations

The transclusion pattern (`group: 'inline', inline: true` with CSS block display) was chosen for consistency. This is acceptable.

### Identity Generation Options Evaluated

1. UUID stored in attrs - Persists across sessions, complicates paste/duplicate
2. Position-based (`getPos()`) - Changes on document edit, could cause re-render issues
3. Ephemeral (generated in component) - Simplest, no persistence concerns

Ephemeral was correctly chosen.

## Items I Chose Not to Flag

1. **Bundle size (2-3MB)** - Already addressed with lazy loading. This is acceptable.

2. **No input rule** - Intentionally different from wiki-links. Users don't type mermaid blocks character by character.

3. **Security** - Mermaid's default DOMPurify + strict mode is sufficient for a WYSIWYG editor.

4. **Phase structure** - Could suggest further consolidation but the 6-phase approach is reasonable for incremental development.

## Rejection Assessment

My suggestion to defer toggle UI for a view-only MVP was rejected. Upon reflection, this rejection is correct:
- Requirements explicitly state editing capability
- A view-only renderer would not meet the stated requirements
- The toggle pattern is proven and not excessively complex

## Final Status

**CONVERGED** - All critical feedback addressed. Plan is ready for implementation.

## Potential Future Issues (Not Blocking)

1. **Copy/paste of mermaid blocks** - May need special handling if users paste from other sources
2. **Syntax highlighting in code edit mode** - Not mentioned, could be a nice-to-have
3. **Diagram zoom/pan for large diagrams** - Out of scope but may surface as user feedback

## Review Confidence

High confidence in convergence assessment. The PLANNER demonstrated thorough understanding of feedback and made appropriate technical decisions.
