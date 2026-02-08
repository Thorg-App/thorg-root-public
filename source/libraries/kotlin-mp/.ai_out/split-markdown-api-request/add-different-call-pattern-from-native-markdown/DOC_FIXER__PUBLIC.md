# DOC_FIXER Report

## Documentation Updated

**CLAUDE.md / Local Docs:**
- No updates needed (no CLAUDE.md references to the changed types)

**Thorg Notes:**
- `t.int.vsc.design.WYSIWYG-editor-server-modeling.md`: Multiple updates to reflect API changes

---

## DOCS_UPDATED

### Design Doc: WYSIWYG Editor Server Modeling

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`

| Section | Change |
|---------|--------|
| API Layout | Replaced "identical request/response structures" with documentation of two distinct request types |
| Message Content | Replaced with "Request Types by Origin" documenting each request type's structure |
| Response Status Values | Added new table documenting all 4 status values including MALFORMED |
| MALFORMED behavior | Added explanation of MALFORMED status and WYSIWYG blocking behavior |
| Why Different Request Types | Added rationale section explaining the design decision |
| Flow 1 Diagram | Changed `handleChange(change, NativeEditor)` to `handleChangeFromNative(request)` |
| Flow 2 Diagram | Changed `handleChange(change, WebviewEditor)` to `handleChangeFromWebview(request)` |
| Architecture | Changed "Single unified method" to "Separate methods per origin" |
| Controller Layer | Updated endpoint descriptions with specific request types |
| Key Data Types | Updated table with new API request/response types and ParsedNativeDocument |

---

## FILES_MODIFIED

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`

---

## RATIONALE

The implementation split `MarkdownEditorChangeApiRequest` into two distinct types:
- `MarkdownNativeEditorChangeApiRequest` - receives full document, server parses frontmatter
- `MarkdownThorgWYSIWYGEditorChangeApiRequest` - receives pre-split content (markdown + frontmatterJson)

This change also added:
- `MALFORMED` status to `MarkdownEditorChangeStatus` for invalid YAML frontmatter
- `ParsedNativeDocument` sealed class with `WithFrontmatter` and `MarkdownOnly` variants
- `MarkdownUtil.trySplit()` method for non-throwing frontmatter parsing

The design doc was the primary documentation that needed updates because it:
1. Incorrectly stated endpoints use "identical request/response structures"
2. Described a "single unified method" that no longer exists
3. Listed old data types that have been replaced
4. Had sequence diagrams with old method signatures

All changes maintain the document's succinct style while accurately reflecting the new implementation.

---

## No Updates Needed

- **CLAUDE.md files**: No references to the changed types
- **Other Thorg notes**: No other notes reference the deleted/changed types (verified via grep)
