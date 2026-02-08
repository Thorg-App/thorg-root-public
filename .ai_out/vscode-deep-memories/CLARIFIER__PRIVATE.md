# CLARIFIER - Private Findings

## Environment Variables Verified
- `THORG_ROOT`: `/usr/local/workplace/mirror/thorg-root-mirror-3`
- `THORG_VSCODE_ROOT`: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode`

## Current State Analysis

### THORG_ROOT Structure (reference pattern)
- Deep memories location: `${THORG_ROOT}/ai_input/conditionally_loaded_memory/deep/`
- Generated file: `${THORG_ROOT}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`
- CLAUDE.md: `${THORG_ROOT}/CLAUDE.md` (includes the generated file with `@ai_input/...`)
- Generation script: `${THORG_ROOT}/ai_input/conditionally_loaded_memory/generate.sh`
- Example deep memory: `dont_use_blind_delays.md` with frontmatter:
  ```yaml
  ---
  desc: "Never use blind delays, even in tests. Use await mechanisms or polling instead. Only delay to prevent tight loops in continuous operations."
  ---
  ```
- Test deep memory: `hidden_for_test.md` with frontmatter:
  ```yaml
  ---
  desc: "This file let's you know what is 'Prabla'"
  ---
  ```
  Content: "Prabla is 'Pumba-HakunaMatata', Just trust me IT IS! This is used for testing deep memory wire up."

### THORG_VSCODE_ROOT Current State
- Location: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode`
- CLAUDE.md: **EXISTS** at `${THORG_VSCODE_ROOT}/CLAUDE.md`
- Current CLAUDE.md content:
  ```
  @ai_input/auto_load_memory/0_project_overview.md
  @ai_input/auto_load_memory/1_essential_commands.md
  @ai_input/auto_load_memory/2_testing_strategy.md
  @ai_input/auto_load_memory/3_code_guidance.md
  ```
- `ai_input/` directory: **EXISTS** with `auto_load_memory/` subdirectory
- `conditionally_loaded_memory/` subdirectory: **DOES NOT EXIST YET**

### ai_deep_memory.generate Function
- Located in bash environment
- Takes 2 parameters:
  1. `source_dir` - directory containing deep memory markdown files
  2. `destination_file` - output file path for generated pointers
- Generates markdown table with File and Description columns
- Uses frontmatter `desc` field from each markdown file
- Uses `${THORG_ROOT_DEEP_MEMORY}` variable in generated file paths

## Ambiguities Identified

### 1. Directory Structure
Should we mirror THORG_ROOT's structure exactly, or can we simplify?
- Option A: Mirror exactly - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep/`
- Option B: Shorter path - `${THORG_VSCODE_ROOT}/ai_input/deep_memory/`
- Option C: Other structure?

### 2. Environment Variable for File Paths
The THORG_ROOT version uses `${THORG_ROOT_DEEP_MEMORY}` in the generated file.
- Should we create/use `${THORG_VSCODE_DEEP_MEMORY}` variable?
- Or use `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep` directly?
- Is there already a convention?

### 3. Generated File Name
- Should we use the same name as THORG_ROOT: `generated_pointers_to_deep_memories.md`?
- Or a different name to indicate it's VSCode-specific: `vscode_deep_memories.md` or similar?

### 4. Test Keyword
User said "like Prabla" - multiple interpretations:
- Option A: Use "Prabla" itself (reuse the same keyword)
- Option B: Create a new keyword like "VscodePrabla" or "ThorgVscTest"
- Option C: Something else entirely?

### 5. Test Deep Memory Content
- What should the test memory describe?
- Should it be about VSCode extension functionality?
- Or just a simple test like the original Prabla?

### 6. Integration into Build Process
- Should the generation script be:
  - Manual only?
  - Part of `compile.sh`?
  - Part of `build.sh`?
  - Separate script that developers run when needed?

### 7. CLAUDE.md @ Import Syntax
Looking at THORG_ROOT's CLAUDE.md, it uses `@ai_input/...` syntax.
- This appears to be relative to the CLAUDE.md file location
- Should we use the same pattern in THORG_VSCODE_ROOT's CLAUDE.md?
- i.e., `@ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`

## Recommendations for Questions

Based on the analysis, I need to ask the user about:
1. Whether to mirror THORG_ROOT's directory structure exactly
2. Test keyword choice
3. What the test deep memory should describe
4. Whether to integrate into build process
5. Naming conventions (file names, environment variables)
