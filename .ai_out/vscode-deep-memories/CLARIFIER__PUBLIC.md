# Clarification Questions for VSCODE Deep Memories Setup

I've analyzed the codebase and identified the following details:

## What I Found

**THORG_VSCODE_ROOT Location:**
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode`

**Current State:**
- THORG_VSCODE_ROOT already has a `CLAUDE.md` file
- THORG_VSCODE_ROOT already has an `ai_input/auto_load_memory/` directory
- The THORG_ROOT pattern uses:
  - Deep memories in: `ai_input/conditionally_loaded_memory/deep/`
  - Generated file: `ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`
  - CLAUDE.md includes it with: `@ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`

**Test Memory in THORG_ROOT:**
- File: `hidden_for_test.md`
- Keyword: "Prabla" (equals "Pumba-HakunaMatata")
- Description: "This file let's you know what is 'Prabla'"

---

## Questions I Need Answered

#QUESTION_FOR_HUMAN: Should we mirror THORG_ROOT's directory structure exactly in THORG_VSCODE_ROOT?
- Option A: Use exact same structure: `ai_input/conditionally_loaded_memory/deep/` and `ai_input/conditionally_loaded_memory/generated/`
- Option B: Use simpler structure since THORG_VSCODE_ROOT is a smaller scope
- My recommendation: Option A (exact mirror) for consistency

#QUESTION_FOR_HUMAN: What test keyword should we use?
- Option A: Reuse "Prabla" (the same keyword as THORG_ROOT)
- Option B: Create a new VSCode-specific keyword like "ThorgVscTest" or "VscodePrabla"
- My recommendation: Option B to keep tests independent

#QUESTION_FOR_HUMAN: What should the test deep memory describe?
- Option A: Simple test like Prabla (e.g., "VscodePrabla is X")
- Option B: Something VSCode-specific (e.g., "How to test VSCode extension features")
- My recommendation: Option A for simplicity

#QUESTION_FOR_HUMAN: Should the generation script be integrated into the build process?
- Option A: Manual script only (like THORG_ROOT currently is)
- Option B: Integrate into `compile.sh`
- Option C: Add to `build.sh`
- My recommendation: Option A for now (manual), can integrate later if needed

#QUESTION_FOR_HUMAN: Should we use the exact same file name for the generated file?
- The THORG_ROOT generated file is named: `generated_pointers_to_deep_memories.md`
- Should THORG_VSCODE_ROOT use the same name, or a different one?
- My recommendation: Same name for consistency

---

## Proposed Structure (pending your answers)

Assuming we mirror THORG_ROOT's structure:

```
${THORG_VSCODE_ROOT}/
├── CLAUDE.md (update to include generated file)
├── ai_input/
│   ├── auto_load_memory/ (already exists)
│   └── conditionally_loaded_memory/
│       ├── README.md (document the setup)
│       ├── generate.sh (script to generate pointers)
│       ├── deep/
│       │   └── [test_keyword].md (test deep memory)
│       └── generated/
│           └── generated_pointers_to_deep_memories.md (auto-generated)
```

Please answer the questions above so I can proceed with implementation.

---

## HUMAN ANSWERS

1. **Directory Structure**: **Option A** - Use exact same structure: `ai_input/conditionally_loaded_memory/deep/` and `.../generated/`
2. **Test Keyword**: **"VSGrubla" will be "Mimba"**
3. **Test Content**: User will handle test content - create placeholder/minimal test file
4. **Build Integration**: **Option A** - Manual script only (like THORG_ROOT)
5. **Generated File Name**: **Same name** - `generated_pointers_to_deep_memories.md` (consistency)

## Requirements Clarified ✓

The requirements are now clear and unambiguous. Ready to proceed to DETAILED_PLANNING phase.
