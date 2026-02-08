# DOC_FIXER Private Notes

## Work Done

Updated the design document at:
`/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.vsc.design.WYSIWYG-editor-server-modeling.md`

### Changes Made

1. **Frontmatter anchor points** - Added two new anchor point references:
   - `sse_config: anchor_point.sse_config_send_to_native`
   - `sse_config_yaml: anchor_point.sse_config_yaml`

2. **SSE Routing section** - Updated to document:
   - WebviewEditor to NativeEditor SSE is disabled by default
   - WHY: VSCode file-watching handles refresh automatically
   - Config flag reference and how to enable if needed

3. **Flow 2 note** - Added note after the diagram explaining SSE step is disabled by default with reference to SSE Routing section

## Decisions

- Kept updates minimal and succinct per CLAUDE.md guidelines
- Did not modify the mermaid diagram itself (would require more invasive changes)
- Added note after diagram instead to explain the optional nature of the SSE step
- Preserved existing document structure and style
