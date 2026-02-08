## Completed: Deep Memory for CLAUDE.md Updates

**What was done:**
- Created deep memory file documenting how to update CLAUDE.md files in the thorg-root monorepo
- Added pointer entry to the deep memory pointer table
- Updated CLAUDE.md to include the new pointer

**Files created/modified:**
- `${THORG_ROOT}/ai_input/memory/deep/how_to_update_claude_md.md` (new) - The deep memory content
- `${THORG_ROOT}/ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md` (modified) - Added pointer entry
- `${THORG_ROOT}/CLAUDE.md` (modified) - Regenerated with new pointer table

**Content of deep memory covers:**
1. Two types of CLAUDE.md files: Generated (root levels) vs Ad-hoc (subdirectories)
2. How to update generated CLAUDE.md files (edit auto_load files, run `claude_md.generate.all_thorg`)
3. How to update ad-hoc CLAUDE.md files (edit directly)
4. When to use each approach (table with scenarios)
5. Emphasis on keeping CLAUDE.md up to date when making code changes

**Notes:**
- The `claude_md.generate.all_thorg` script did not work properly in the Docker/mirror environment (the `md.front_matter.as_json` pipeline produced empty results). Manual regeneration was performed instead.
- The deep memory follows the established format with `desc:` frontmatter as required.
