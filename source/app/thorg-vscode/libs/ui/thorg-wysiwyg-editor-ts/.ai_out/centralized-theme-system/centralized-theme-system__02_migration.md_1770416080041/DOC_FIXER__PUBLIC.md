# Documentation Fix: Phase 02 Theme Flexibility Extension

## Files Updated

### thorg-wysiwyg-editor-ts/CLAUDE.md
Updated to reflect Phase 02 changes:

1. **Architecture section**: Changed "including `--thorg-editor-*` variables" to "including editor-related variables" (no longer only `--thorg-editor-*`).

2. **Theming section**: Replaced single-namespace description with dual-namespace documentation:
   - `--thorg-editor-*` for base editor properties
   - `--thorg-transclusion-*` and `--thorg-table-*` for per-side borders, source pill, terminal marks, table layout
   - Added references to new types: `BorderEdge`, `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme`
   - Added reference to `EditorThemeDefaults.ts` for layout defaults

3. **Testing section**: Added Playwright E2E testing alongside Vitest. Referenced key E2E spec files.

## Files Reviewed -- No Updates Needed

### thorg-react-primitives/CLAUDE.md
- Theme Module section says: "`useApplyThemeVariables(theme)` sets all CSS custom properties (`--thorg-*`) on `:root`"
- This is still accurate at the right abstraction level. The `--thorg-*` glob covers both `--thorg-editor-*` and `--thorg-transclusion-*`.

### thorg-core-data-only-ts/CLAUDE.md
- States: "Pure `const` data values (e.g., theme layout defaults) are allowed alongside interfaces/types"
- Still accurate. The new types (`BorderEdge`, `TransclusionSourcePillTheme`, etc.) and defaults (`EditorThemeDefaults.ts`) fit within this description.

### Code Comments (TSDoc / CSS)
- All new interfaces (`BorderEdge`, `TransclusionSourcePillTheme`, `TransclusionTerminalMarksTheme`) have clear TSDoc.
- CSS pseudo-elements for terminal marks and source pill prefix have section headers and inline comments.
- No additional code comments needed.

### Thorg Notes
- No `thorg://notes/` references found in changed files.
- The thorg-react-primitives note (`zb5thy3as4cmzhzy0umojns`) doesn't reference theme details -- no update needed.

### Anchor Points
- No anchor points exist in the changed files.
