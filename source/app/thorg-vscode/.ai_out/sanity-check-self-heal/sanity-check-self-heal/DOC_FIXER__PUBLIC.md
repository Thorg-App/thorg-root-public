# DOC_FIXER__PUBLIC.md - Sanity Check Self-Heal

## Summary

Updated documentation to reflect the new self-healing behavior of sanity check.

## Documentation Updated

**CLAUDE.md / Local Docs:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/ai_input/memory/auto_load/1_essential_commands.md`: Updated sanity check comment from "validates artifacts" to "self-heals missing artifacts"
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/CLAUDE.md`: Regenerated via `claude_md.generate.all_thorg`

**Code Comments Verified:**
- `sanityCheck.gradle.kts`: Contains clear KDoc comments explaining self-healing behavior
- `vscTasks.gradle.kts`: New `copyDevCliJarToVsc` task has proper AnchorPoint (`anchor_point.copyDevCliJarToVsc`)
- Error messages in ensure tasks are clear and actionable

**Thorg Notes:**
- No updates needed - existing thorg://notes references in vscTasks.gradle.kts are unrelated to the new self-healing feature

## Changes Made

### 1_essential_commands.md

**Before:**
```bash
# Quick sanity check (~4-5 seconds) - validates artifacts + basic server functionality
./sanity_check.sh  # or on Windows: .\sanity_check.ps1
```

**After:**
```bash
# Sanity check (~5s if artifacts present, longer if rebuilding)
# Self-heals missing artifacts (KotlinJS libs, server JAR, DevCli JAR) then runs basic tests
./sanity_check.sh  # or on Windows: .\sanity_check.ps1
```

## Verification

- Ran `./gradlew sanityCheck` - passes successfully
- Configuration cache works correctly
