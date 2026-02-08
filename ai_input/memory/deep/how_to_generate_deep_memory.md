---
desc: "How to create, update, and regenerate deep memories for Claude context management."
---

## What is Deep Memory?

Deep memory allows Claude to access detailed information on-demand WITHOUT loading everything into context upfront. Instead of bloating context with all instructions, Claude sees a table of pointers and reads the full content only when relevant.

## Creating or Updating a Deep Memory

### 1. Choose the appropriate level (for new files)

Deep memories can exist at different levels in the monorepo:

| Level | Path | Use when |
|-------|------|----------|
| Thorg Root | `${THORG_ROOT}/ai_input/memory/deep/` | Cross-cutting concerns (principles, general patterns) |
| Kotlin-MP | `${THORG_KOTLIN_MP_ROOT}/ai_input/memory/deep/` | Kotlin/server-specific guidance |
| VSCode | `${THORG_VSCODE_ROOT}/ai_input/memory/deep/` | TypeScript/extension-specific guidance |

**Rule**: Place deep memory at the most specific level where it applies.

### 2. Create or edit the markdown file

**For new files**: `${CHOSEN_LEVEL}/ai_input/memory/deep/<descriptive_name>.md`

**For updates**: Edit the existing file directly.

Required format:
```md
---
desc: "Brief one-line description that appears in the pointer table."
---

## Content

Detailed instructions, examples, or guidance here.
```

**Critical**: The `desc` frontmatter field is REQUIRED. Generation will fail without it.

**Note on updates**: If you change the `desc` field, the pointer table will reflect the new description after regeneration.

### 3. Regenerate CLAUDE.md

After creating/modifying deep memory files, regenerate:

```bash
# For thorg-root level
claude_md.generate "${THORG_ROOT}"

# For all levels at once
claude_md.generate.all_thorg
```

This runs `ai_deep_memory.generate` which:
1. Scans `ai_input/memory/deep/` for markdown files
2. Extracts `desc` from each file's frontmatter
3. Generates `ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md`
4. Regenerates `CLAUDE.md` with the updated pointer table

## Naming Conventions

Use descriptive snake_case names:
- `in_tests__<topic>.md` - Testing-related guidance
- `dont_<anti_pattern>.md` - Anti-patterns to avoid
- `how_to_<action>.md` - Procedural guidance
- `principles__<topic>.md` - Design principles

## Verification

After regeneration, verify changes in:
- `${LEVEL}/ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md`
- `${LEVEL}/CLAUDE.md` (in the deep_memory_pointers section)

For new files: confirm the entry appears in the table.
For updates: confirm the `desc` change is reflected (if modified).
