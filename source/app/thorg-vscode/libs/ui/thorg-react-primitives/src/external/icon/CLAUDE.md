- ICONs in external/icon hierarchy MUST be named as WHAT they represent.
- NOT how they look like.

## Icon Sizing Pattern: Typography-Inspired Approach

For icons with elements that extend beyond the main graphic (like badges), we use a
typography-inspired sizing model:

- **Main graphic = x-height**: The primary visual element (e.g., papers) is sized to match
  the requested `size` prop, similar to how typography's x-height determines visual size.
- **Extended elements = descenders**: Secondary elements (e.g., badges) extend below the
  main graphic, like typographic descenders extend below the baseline.

### Implementation

When an icon has elements extending beyond the main graphic:

1. Calculate `effectiveSize = size * (viewBoxSize / mainGraphicHeight)`
2. Apply `overflow: visible` in CSS to prevent clipping
3. The main graphic renders at the requested size; extended elements render proportionally below

### Example: WikiLinkHasMultipleTargetNotesIcon

- ViewBox: 24x24
- Papers occupy: 16 SVG units (y: 2-18)
- Badge extends: ~5 units below papers (y: 15-23)
- Scale factor: 24/16 = 1.5

When `size=14`:
- effectiveSize = 14 * 1.5 = 21px
- SVG renders at 21px, papers are 16/24 of that = 14px
- Badge extends ~4px below (5 * 21/24 = 4.375px)