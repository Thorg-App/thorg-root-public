# LLM Notes Context Rollup - Implementation Plan (Revised)

## Overview

This plan outlines the implementation of a CLI tool that generates an LLM-friendly rolled-up context file from external notes. The tool will collect all notes from the external vault and format them into a single markdown file with XML-wrapped content.

---

## Feedback Response Summary

### 1. CRITICAL: Missing XML Character Escaping
**ACCEPT** - This is a valid critical issue that must be addressed.

Note names follow a strict pattern (alphanumeric with dots), but titles can contain special characters like `&`, `<`, `>`, `"`. The escaping function will be added.

### 2. STRONGLY RECOMMENDED: Over-engineering concern (Kernel vs File-Based)
**ACCEPT** - After careful analysis, the file-based approach is the better choice.

**Rationale for accepting file-based approach:**
- The reviewer's PARETO argument is compelling: ~60 lines vs ~200 lines
- Performance improvement: ~100ms vs ~2s kernel startup
- `FrontMatterProcessor` + `YamlMapperDefault()` are readily available in production code
- External vault contains only real notes (no stubs) - stub filtering is unnecessary
- Title fallback logic is simple: `frontmatter["title"] ?: fileNameWithoutExtension`

### 3. ACCEPT: Test infrastructure in production code
No longer applicable - file-based approach eliminates `ThorgKernelTestSetup` usage.

### 4. ACCEPT: Incomplete empty vault validation
Will add proper `.md` file count check.

### 5. ACCEPT (Minor): Configuration validation message improvement
Will use `PrerequisiteNotMetException` for THORG_ROOT missing.

### 6. ACCEPT (Minor): Add note count to success message
Will add final summary with note count.

---

## 1. Approach Decision: File-Based (Revised)

### Recommendation: Use direct file-based approach with FrontMatterProcessor

**Reasons:**
1. **PARETO Principle**: ~60 lines vs ~200 lines (80/20 rule)
2. **Performance**: ~100ms vs ~2s kernel startup
3. **Simplicity**: No kernel state management, initialization, or cleanup
4. **Sufficiency**: All required functionality available via `FrontMatterProcessor`
5. **No Stubs**: External vault contains only real notes after publish

---

## 2. File Locations

### New Files to Create

| File | Purpose |
|------|---------|
| `kotlin-jvm/thorgDevCli/src/main/kotlin/com/thorg/devCli/shellWrapped/vault/RollUpNotesContextForLlmMain.kt` | Main entry point CLI |
| `kotlin-jvm/thorgDevCli/src/test/kotlin/com/thorg/devCli/shellWrapped/vault/RollUpNotesContextForLlmTest.kt` | Unit tests |

**Note:** Simplified to 2 files since the tool is now much simpler.

### Generated Shell Wrapper

After build, the command will be available as:
```bash
thorg_dev.vault.roll_up_notes_context_for_llm.kt
```

---

## 3. Implementation

### Complete Implementation

**`RollUpNotesContextForLlmMain.kt`:**

Key components:
1. `main()` - Entry point with error handling
2. `validatePrerequisites()` - Checks vault exists, has .md files, output file exists
3. `readNotesFromVault()` - Reads .md files and parses frontmatter using `FrontMatterProcessor`
4. `formatAllNotes()` - Sorts and formats all notes
5. `formatNote()` - Formats single note with XML escaping
6. `escapeXmlAttribute()` - Escapes `&`, `<`, `>`, `"`, `'` for XML safety
7. `PrerequisiteNotMetException` - User-caused exception for missing prerequisites

---

## 4. Testing Strategy

### Unit Tests

**`RollUpNotesContextForLlmTest.kt`:**

Test coverage:
- `escapeXmlAttribute`: ampersand, angle brackets, quotes, apostrophes, combinations, no-op
- `formatNote`: XML structure with escaped attributes
- `formatAllNotes`: alphabetical sorting (case-insensitive), header inclusion

**Note:** Integration test is NOT required for file-based approach. Unit tests provide sufficient coverage.

---

## 5. Build and Test Commands

```bash
# Build the CLI
./gradlew :kotlin-jvm:thorgDevCli:build

# Run unit tests
./gradlew :kotlin-jvm:thorgDevCli:test --tests "*RollUpNotesContextForLlmTest"

# Execute the CLI (after build)
thorg_dev.vault.roll_up_notes_context_for_llm.kt
```

---

## 6. Implementation Checklist

- [ ] Create `RollUpNotesContextForLlmMain.kt` with all logic
- [ ] Create `RollUpNotesContextForLlmTest.kt` with unit tests
- [ ] Build and verify shell wrapper generated
- [ ] Manual testing with real external vault
- [ ] Verify XML escaping works correctly

---

## Summary of Changes from Original Plan

| Aspect | Original | Revised |
|--------|----------|---------|
| Approach | Kernel-based | File-based |
| Lines of Code | ~200 | ~100 |
| Files | 4 new files | 2 new files |
| Performance | ~2s | ~100ms |
| XML Escaping | Missing | Added |
| Vault Validation | Incomplete | Complete (checks .md count) |
| THORG_ROOT Error | IllegalArgumentException | PrerequisiteNotMetException |
| Success Message | Basic | Includes note count |
| Integration Test | Optional | Removed (unnecessary) |
| Dependencies | ThorgKernelTestSetup | FrontMatterProcessor only |

---

## READY_FOR_IMPLEMENTATION

The plan addresses all critical and strongly recommended feedback points. The file-based approach is simpler, faster, and sufficient for the requirements.
