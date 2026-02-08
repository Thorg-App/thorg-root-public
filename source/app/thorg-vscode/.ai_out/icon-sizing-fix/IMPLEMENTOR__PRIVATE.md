# IMPLEMENTOR__PRIVATE.md

## Implementation Notes

### Scale Factor Calculation

The scale factor is derived from the SVG structure:
- ViewBox: 24x24
- Papers occupy y-range: 2 to 18 (16 units)
- Badge center at y=19, radius=4, extends to y=23

Formula: `SIZE_SCALE_FACTOR = viewBoxSize / papersHeight = 24 / 16 = 1.5`

### CSS Decisions

- Added `overflow: visible` to internal icon CSS (PapersOverlaidOnEachOtherHasNumber.css) rather than WikiLinkHasMultipleTargetNotesIcon.css because:
  1. The SVG element is rendered by the internal icon
  2. The internal icon's CSS already applies to the SVG
  3. Keeps styling concerns in one place

- Created WikiLinkHasMultipleTargetNotesIcon.css even though it's empty (just has a comment) to:
  1. Follow the pattern of having a CSS file for each component
  2. Provide a place for future WikiLink-specific styling if needed
  3. Document the sizing pattern at the semantic level

### Test Update Rationale

Updated existing tests rather than adding parallel tests because:
1. The scale factor is now core behavior, not an optional feature
2. The old tests would fail with the new implementation
3. Tests document expected behavior - they should reflect actual behavior

### Deviations

None. Followed the simplified plan from review exactly.

### Known Issues

- The test environment in thorg-react-primitives has dependency resolution issues (`@vitejs/plugin-react` not found). This is a pre-existing issue unrelated to these changes. The tests should pass once the environment issues are resolved.

### Future Considerations

- If more icons adopt this typography-inspired sizing pattern, consider:
  1. Extracting the scale factor calculation to a shared utility
  2. Creating a higher-order component or hook for scaled icons
  3. Adding the scale factor as a prop to the internal icon (rejected in this implementation per plan)
