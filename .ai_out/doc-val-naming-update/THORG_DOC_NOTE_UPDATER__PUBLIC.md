# Doc-Val Naming Update - Summary

## Changes Made

Updated thorg notes to align with the new doc-value naming convention for JSON config files.

### Files Modified

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.int.bkt.doc-val-json-config-pattern.md`
2. `/usr/local/workplace/mirror/thorg-root-mirror-2/dendron_notes/thorg-vault/t.ext.data.type.workspace.thorg-dir.data.workspace_config_json.md`

### Naming Convention Changes

| Old Convention | New Convention |
|----------------|----------------|
| `_docFormat` | `_doc_format__thorg_doc_do_not_edit` |
| `_doc` | `_top_level__thorg_doc_do_not_edit` |
| `<key>_doc` | `<key>__thorg_doc_do_not_edit` |

### Rationale

The new naming convention:
- Uses snake_case consistently (`_doc_format` instead of `_docFormat`)
- Adds `__thorg_doc_do_not_edit` suffix to make doc keys clearly distinguishable and to discourage manual editing
- Makes it explicit that `_top_level` is for top-level documentation (previously just `_doc`)

### Update Details

Both files had their:
- `updated` frontmatter field changed to current timestamp (1768837045351)
- Example JSON blocks updated to use new key names
- Descriptive text updated to reference new pattern names
