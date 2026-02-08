---
desc: "How to update CLAUDE.md files: generated (via auto_load) vs ad-hoc (direct edit)."
---

## Two Types of CLAUDE.md Files

### 1. Generated CLAUDE.md (Root Levels)

Located at:
- `${THORG_ROOT}/CLAUDE.md`
- `${THORG_VSCODE_ROOT}/CLAUDE.md`
- `${THORG_KOTLIN_MP_ROOT}/CLAUDE.md`

**DO NOT edit directly.** These are generated from `ai_input/memory/auto_load` files.

#### How to Update

1. **Edit** files in `${LEVEL}/ai_input/memory/auto_load/*.md`
2. **Regenerate** by running:
   ```bash
   claude_md.generate.all_thorg
   ```

#### How Generation Works

- `CLAUDE.includes` specifies the source directory (e.g., `${THORG_ROOT}/ai_input/memory/auto_load`)
- `claude_md.generate` reads files from that directory, wraps each in `<file name="...">` tags
- Deep memory pointers are auto-generated into `9_generated_pointers_to_deep_memories.md`

### 2. Ad-hoc CLAUDE.md (Subdirectories)

**Edit directly.** These provide local context for specific directories. Examples:
- `${THORG_VSCODE_ROOT}/src/CLAUDE.md`
- `${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer/CLAUDE.md`

No generation step required.

## When to Update

| Scenario | Action |
|----------|--------|
| Change affects broad area (testing patterns, coding standards) | Update auto_load file, regenerate |
| Change is directory-specific (local patterns, specific commands) | Update/create ad-hoc CLAUDE.md |
| Adding new deep memory | Create in `ai_input/memory/deep/`, regenerate |
| Making code changes | Check if related CLAUDE.md needs update |

## Keep CLAUDE.md Up to Date

When making code changes:
1. Check if the change affects documented patterns or commands
2. Update the relevant CLAUDE.md (auto_load file OR ad-hoc file)
3. If auto_load was modified, run `claude_md.generate.all_thorg`
