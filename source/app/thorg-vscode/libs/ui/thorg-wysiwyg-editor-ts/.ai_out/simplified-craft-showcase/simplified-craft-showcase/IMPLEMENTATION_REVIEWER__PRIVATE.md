## Review: Simplified Craft Design Showcase

### Review methodology

1. Ran `sanity_check.sh` -- vitest unit tests pass, Playwright E2E failures are pre-existing on master (not introduced by this change).
2. Confirmed this branch (`simplified-craft-showcase`) adds only new files in `.ai_out/` -- no production code modified.
3. Performed line-by-line CSS comparison between original and mini.
4. Validated HTML structure with a Python parser.
5. Rendered mini page in Playwright and captured full-page screenshot for visual verification.
6. Compared screenshot against the reference image from the task.

### CSS comparison findings

The mini CSS is the original CSS with two categories of removals:
- **Showcase-only chrome styles**: `.showcase-header`, `.showcase-nav`, `.showcase-section`, `.showcase-subsection`, `.showcase-example`, `.showcase-example-label`, `.showcase-row`, `.showcase-item`, `.showcase-item-label`, `.color-legend` and all sub-selectors.
- **COLOR LEGEND section**: The entire `COLOR LEGEND (Showcase Only)` CSS section at the bottom.

All editor component styles are preserved identically:
- `:root` design tokens
- `.editor-preview` typography (h1-h6, p, strong, em)
- `.wikiLink` (all states: resolved, broken, loading, error, footnote-style)
- `.standardTransclusion` (all states, all levels, source pill, header, content, loading, error, notFound, loop)
- `.editor-preview table/th/td` (all table styles including wiki-links-in-tables and transclusion-in-table-cell)
- `.editor-preview blockquote` (including cite)
- `.editor-preview pre/code` (fenced and inline)
- `.editor-preview ul/ol/li` (lists)
- `.editor-preview hr` (horizontal rules)
- Focus states, HTML inline elements (mark, ins, u, kbd, sub, sup)

### HTML structure findings

- All tags properly nested and closed.
- Correct class names used throughout.
- No showcase chrome classes present in HTML.
- Transclusion hierarchy: level-1 > level-2 > level-3 correctly nested.

### Visual verification

Screenshot matches reference image style. Diamond terminal marks, progressive border colors, code block language label, blockquote styling, table with wiki links -- all render correctly.
