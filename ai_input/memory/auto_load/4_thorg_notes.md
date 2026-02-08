## Thorg Notes for Documentation 💡

Code references notes via `[title](thorg://notes/<NOTE_ID>)` links. Notes are at `${THORG_ROOT}/dendron_notes/thorg-vault/*.md`.

### Accessing Notes

**By ID:**
```bash
rg -l -g "*.md" "id:.*${NOTE_ID}" ${THORG_ROOT}/dendron_notes/thorg-vault | xargs cat
```

**By name:** `cat ${THORG_ROOT}/dendron_notes/thorg-vault/${note_exact_name}.md`

**Search:** Use ripgrep on the vault directory.

### Note Structure

- **Wiki links:** `[[note_name]]` or `![[transcluded_note]]`
- **Anchor points:** `ap:` in frontmatter — searchable markers linking notes to code.
  - Anchor points format `anchor_point.UUID.E`/`ap.UUID.E` (older APs do not have `.E` suffix)
  - References to anchor points from code: When AP has extra prefix such as `ref.` in `ref.anchor_point.UUID.E`, that is a **reference-to** `anchor_point.UUID.E` and NOT the anchor point itself.

### Maintenance

When updating code with note references, update related notes. Keep documentation SUCCINCT² — focus on relationships and high-level concepts; low-level details should be discoverable via AnchorPoints.