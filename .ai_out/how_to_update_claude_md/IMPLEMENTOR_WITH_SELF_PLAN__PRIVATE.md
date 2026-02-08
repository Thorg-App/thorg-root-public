## Implementation Notes

### Task Completed
Created deep memory for how to update CLAUDE.md files.

### Steps Executed
1. Read reference deep memory (`how_to_generate_deep_memory.md`) for format
2. Analyzed generation scripts (`CLAUDE.generate.sh`, `claude_md.generate`, `ai_deep_memory.generate`)
3. Created deep memory file at `ai_input/memory/deep/how_to_update_claude_md.md`
4. Attempted automatic regeneration - failed due to environment limitations
5. Manually updated:
   - `ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md` - added new entry
   - `CLAUDE.md` - restored pointer table and added new entry

### Environment Issue
The `claude_md.generate.all_thorg` command runs but the `md.front_matter.as_json` pipeline produces empty output in this Docker environment. This is likely due to missing dependencies or tooling that the function relies on. The workaround was to manually add the entry to both the pointer file and the CLAUDE.md.

### Files Changed
| File | Change |
|------|--------|
| `ai_input/memory/deep/how_to_update_claude_md.md` | New file |
| `ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md` | Added entry |
| `CLAUDE.md` | Updated pointer table |

### No Tests
Documentation-only change - no tests required per task specification.
