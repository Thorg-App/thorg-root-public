# HTML Support Research - Private Notes

## Research Session: 2026-01-24

### Key Discoveries

1. **Milkdown's Current HTML Handling**
   - `preset-commonmark` includes `filterHTMLPlugin` that strips HTML from markdown
   - Removing `filterHTMLPlugin` allows HTML to pass through
   - Maintainer confirmed HTML/MDX support is "a major direction" but "still far from complete"

2. **GitHub Issue #1249 Insights**
   - Original author @kyr0 wanted image sizing via `<img width="..." />`
   - @quank123wip proposed scoped blocks (`html-block`) as safer alternative
   - Discussion revealed complexity of full HTML support vs surgical approach

3. **Remark/Rehype Ecosystem**
   - `remark-rehype` + `rehype-raw` is the standard approach for HTML in markdown
   - Requires `allowDangerousHtml: true` flag (intentionally scary name)
   - `rehype-sanitize` recommended for security
   - Heavy dependency chain for full HTML support

4. **ProseMirror Constraints**
   - Schema defines what nodes/marks are allowed
   - Unknown content is discarded (not configurable)
   - Adding HTML support requires schema changes
   - Can use NodeViews for custom rendering

5. **Security Landscape**
   - DOMPurify is OWASP-recommended sanitizer
   - TipTap has known XSS vulnerabilities without sanitization
   - Allowlist approach is safer than blocklist
   - Browser Sanitizer API is emerging but not widely adopted

### Approaches Identified

1. **Full HTML Support** (remark-rehype + rehype-raw pipeline)
2. **Scoped HTML Blocks** (triple-backtick html-block)
3. **Surgical HTML Nodes** (specific nodes for img/br/ins)
4. **Pandoc-style Attributes** (![](img.jpg){width=100})
5. **Custom Markdown Extensions** (avoid HTML entirely)

### 80/20 Analysis

The surgical approach (Option 3) delivers ~80% of the value:
- Covers the main use cases: image sizing, underline, line breaks
- Minimal security surface
- Follows existing plugin patterns in codebase
- No heavy dependencies

### Open Questions Remaining
- Does Milkdown have plans for official HTML plugin?
- What's the priority for transclusion/wiki-link vs HTML in this project?
- Is server-side sanitization available as backup?

### Sources Consulted
- GitHub Issue #1249 (direct fetch)
- Milkdown docs and discussions
- remark/rehype ecosystem docs
- ProseMirror guide and reference
- DOMPurify documentation
- TipTap security discussions
