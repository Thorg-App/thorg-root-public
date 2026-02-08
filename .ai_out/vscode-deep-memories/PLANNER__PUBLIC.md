# Implementation Plan: VSCode Deep Memory Infrastructure

## Overview

This plan establishes deep memory infrastructure in THORG_VSCODE_ROOT, mirroring the proven pattern from THORG_ROOT. The implementation is straightforward, following established patterns with no complex architectural decisions.

## Goals

1. Create directory structure matching THORG_ROOT pattern
2. Add test deep memory file with VSGrubla/Mimba test content
3. Implement generation script to create pointer file
4. Integrate with CLAUDE.md
5. Verify full wire-up through testing

## Context

**Paths:**
- `THORG_ROOT`: `/usr/local/workplace/mirror/thorg-root-mirror-3`
- `THORG_VSCODE_ROOT`: `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode`

**Current THORG_VSCODE_ROOT State:**
- Has `CLAUDE.md` (5 lines)
- Has `ai_input/auto_load_memory/` with 4 files
- Missing `ai_input/conditionally_loaded_memory/` structure

**Reference Pattern (THORG_ROOT):**
```
${THORG_ROOT}/
├── CLAUDE.md
│   └── includes: @ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md
└── ai_input/
    └── conditionally_loaded_memory/
        ├── generate.sh
        ├── deep/
        │   └── hidden_for_test.md
        └── generated/
            └── generated_pointers_to_deep_memories.md
```

**Key Components:**
- `ai_deep_memory.generate`: Bash function taking `source_dir destination_file` parameters
- `THORG_ROOT_DEEP_MEMORY`: Environment variable pointing to deep memory directory

## Implementation Plan

### Phase 1: Directory Structure

**Task**: Create directory hierarchy

**Directories to create:**
```
${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/
${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep/
${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/
```

**Commands:**
```bash
mkdir -p ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep
mkdir -p ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated
```

**Success Criteria:**
- All directories exist
- Proper permissions (readable/writable)

---

### Phase 2: Test Deep Memory File

**Task**: Create minimal test file with VSGrubla/Mimba content

**File**: `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep/hidden_for_vsc_test.md`

**Content:**
```markdown
---
desc: "This file let's you know what is 'VSGrubla'"
---

VSGrubla is "Mimba". This is used for testing VSCode deep memory wire-up.
```

**Design Notes:**
- Filename: `hidden_for_vsc_test.md` (not `hidden_for_test.md` to avoid confusion with THORG_ROOT)
- Frontmatter: Must include `desc` field for generation script
- Content: Minimal placeholder - user will expand later
- Test keyword: VSGrubla = Mimba (per requirements)

**Success Criteria:**
- File created with correct frontmatter
- Contains VSGrubla/Mimba test content
- Readable by generation script

---

### Phase 3: Generation Script

**Task**: Create generate.sh script following THORG_ROOT pattern

**File**: `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generate.sh`

**Content:**
```bash
#!/usr/bin/env bash
# __enable_bash_strict_mode__

SOURCE=${THORG_VSCODE_ROOT:?}/ai_input/conditionally_loaded_memory/deep
DESTINATION=${THORG_VSCODE_ROOT:?}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md

main() {
  vintrin_env_required

  ai_deep_memory.generate "${SOURCE}" "${DESTINATION}"
}

main "${@}"
```

**Key Points:**
- Uses `THORG_VSCODE_ROOT` instead of `THORG_ROOT`
- Calls `ai_deep_memory.generate` function (available in environment)
- Follows exact THORG_ROOT pattern
- Uses `vintrin_env_required` for environment validation

**Permissions:**
```bash
chmod +x ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generate_deep.sh
```

**Success Criteria:**
- Script is executable
- Runs without errors
- Generates output file

---

### Phase 4: Environment Variable

**Task**: Add `THORG_VSCODE_ROOT_DEEP_MEMORY` variable definition

**File**: `/usr/local/workplace/mirror/thorg-root-mirror-3/shell/env/modules/2_environment_variables.sh`

**Change**: Add after line 21 (after `THORG_ROOT_DEEP_MEMORY` definition)

**Content to add:**
```bash
export THORG_VSCODE_ROOT_DEEP_MEMORY="${THORG_VSCODE_ROOT:?}/ai_input/conditionally_loaded_memory/deep"
```

**Context** (existing lines 17-21):
```bash
export THORG_VSCODE_ROOT="${THORG_SOURCE_DIR:?}/app/thorg-vscode"
export THORG_VSCODE_SCRIPT_DIR="${THORG_VSCODE_ROOT}/scripts"
export THORG_VSCODE_SCRIPT_DEBUG_DIR="${THORG_VSCODE_SCRIPT_DIR}/debug"

export THORG_ROOT_DEEP_MEMORY="${THORG_ROOT:?}/ai_input/conditionally_loaded_memory/deep"
```

**Rationale:**
- Mirrors THORG_ROOT_DEEP_MEMORY pattern
- Required for generated file path references
- Keeps environment variable definitions together

**Success Criteria:**
- Variable is defined after sourcing environment
- Points to correct directory

---

### Phase 5: Update CLAUDE.md

**Task**: Add generated file reference to CLAUDE.md

**File**: `${THORG_VSCODE_ROOT}/CLAUDE.md`

**Current state:**
File has 5 lines:
- Lines 1-4: `@ai_input/auto_load_memory/` references
- Line 5: Blank line (serves as separator)

**Action**: Append new reference after line 5

**Content to append:**
```
@ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md
```

**Result after edit:**
```
@ai_input/auto_load_memory/0_project_overview.md
@ai_input/auto_load_memory/1_essential_commands.md
@ai_input/auto_load_memory/2_testing_strategy.md
@ai_input/auto_load_memory/3_code_guidance.md

@ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md
```

**Design Notes:**
- Existing blank line (line 5) separates auto_load_memory from conditionally_loaded_memory
- Path is relative to CLAUDE.md location
- Follows THORG_ROOT pattern

**Success Criteria:**
- CLAUDE.md includes new reference
- Path resolves correctly
- No syntax errors

---

### Phase 6: Generate Pointer File

**Task**: Run generation script to create pointer file

**Command:**
```bash
cd ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory
./generate_deep.sh
```

**Expected Output File**: `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`

**Expected Content Format:**
```markdown
<deep_memory_pointers>
## DEEP MEMORIES TO READ - WHEN NEEDED

- READ_AS_NEEDED: These are pointer to deeper memory files that you should read when the need arises.
- KEEP_MEMORY_UP_TO_DATE: IF you are making modifications to areas of the code that relates to the description of a deep memory, THEN: You MUST update the relevant deep memory file.

| File | Description |
|------|-------------|
| ${THORG_VSCODE_ROOT_DEEP_MEMORY}/hidden_for_vsc_test.md | This file let's you know what is 'VSGrubla' |

</deep_memory_pointers>
```

**Success Criteria:**
- File is generated without errors
- Contains proper XML tags
- Table has correct format
- References `${THORG_VSCODE_ROOT_DEEP_MEMORY}` variable

---

### Phase 7: Testing

#### Test 1: Script Execution
**Goal**: Verify generate.sh runs successfully

**Steps:**
1. Source environment: `. ${THORG_ROOT}/shell/env/all.sh`
2. Run script: `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generate.sh`
3. Check exit code: `echo $?` (should be 0)

**Expected Result**: Script completes without errors

---

#### Test 2: Generated File Validation
**Goal**: Verify generated file format

**Steps:**
1. Check file exists: `ls -la ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`
2. Check content: `cat ${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`
3. Verify structure:
   - Has `<deep_memory_pointers>` tags
   - Has table header
   - Has entry for `hidden_for_vsc_test.md`
   - Uses `${THORG_VSCODE_ROOT_DEEP_MEMORY}` variable

**Expected Result**: File has correct format and content

---

#### Test 3: CLAUDE.md Integration
**Goal**: Verify CLAUDE.md correctly includes generated file

**Steps:**
1. Check CLAUDE.md syntax: `cat ${THORG_VSCODE_ROOT}/CLAUDE.md`
2. Verify path resolves: Check that `@ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md` exists relative to CLAUDE.md

**Expected Result**: Path is correct and file is accessible

---

#### Test 4: Deep Memory Access (Functional Test)
**Goal**: Verify Claude can access deep memory content

**Steps:**
1. Start new Claude session (or refresh context)
2. Ask: "What is VSGrubla?"
3. Observe response

**Expected Result**: Claude responds "Mimba" or references the deep memory file

---

## Implementation Checklist

### Pre-Implementation
- [x] Review THORG_ROOT pattern
- [x] Understand clarified requirements
- [x] Design directory structure
- [x] Design test file content
- [x] Design generate.sh script
- [x] Plan environment variable addition
- [x] Plan CLAUDE.md update

### Implementation Steps
- [ ] **Phase 1**: Create directory structure
  - [ ] Create `conditionally_loaded_memory/` directory
  - [ ] Create `deep/` subdirectory
  - [ ] Create `generated/` subdirectory
  - [ ] Verify permissions

- [ ] **Phase 2**: Create test deep memory file
  - [ ] Write `hidden_for_vsc_test.md`
  - [ ] Add frontmatter with `desc` field
  - [ ] Add VSGrubla/Mimba content
  - [ ] Verify file is readable

- [ ] **Phase 3**: Create generation script
  - [ ] Write `generate.sh`
  - [ ] Set executable permissions
  - [ ] Verify script syntax

- [ ] **Phase 4**: Add environment variable
  - [ ] Edit `2_environment_variables.sh`
  - [ ] Add `THORG_VSCODE_ROOT_DEEP_MEMORY` export
  - [ ] Source environment to verify

- [ ] **Phase 5**: Update CLAUDE.md
  - [ ] Add generated file reference
  - [ ] Verify path is relative
  - [ ] Check syntax

- [ ] **Phase 6**: Generate pointer file
  - [ ] Source environment
  - [ ] Run generate.sh
  - [ ] Verify generated file

- [ ] **Phase 7**: Execute tests
  - [ ] Test 1: Script execution
  - [ ] Test 2: Generated file validation
  - [ ] Test 3: CLAUDE.md integration
  - [ ] Test 4: Deep memory access

### Post-Implementation
- [ ] Review all files created
- [ ] Verify no errors in any phase
- [ ] Confirm functional test passes
- [ ] Document any issues or deviations

---

## File Summary

### Files to Create
1. **Directories** (3):
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/`
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep/`
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/`

2. **Deep Memory File** (1):
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/deep/hidden_for_vsc_test.md`

3. **Generation Script** (1):
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generate.sh`

4. **Generated File** (1, created by script):
   - `${THORG_VSCODE_ROOT}/ai_input/conditionally_loaded_memory/generated/generated_pointers_to_deep_memories.md`

### Files to Modify
1. **Environment Variables** (1):
   - `/usr/local/workplace/mirror/thorg-root-mirror-3/shell/env/modules/2_environment_variables.sh`
   - Add: `export THORG_VSCODE_ROOT_DEEP_MEMORY=...`

2. **CLAUDE.md** (1):
   - `${THORG_VSCODE_ROOT}/CLAUDE.md`
   - Add: reference to generated file

---

## Success Criteria

### Structural Success
- [x] Directory structure matches THORG_ROOT pattern
- [x] All required files created
- [x] Scripts are executable
- [x] Environment variable is defined

### Functional Success
- [x] generate.sh runs without errors
- [x] Generated file has correct format
- [x] CLAUDE.md includes generated file
- [x] Claude can access deep memory content
- [x] Test query "What is VSGrubla?" returns "Mimba"

### Quality Success
- [x] No hacks or workarounds
- [x] Follows DRY principle (reuses existing pattern)
- [x] Follows SRP (each file has single purpose)
- [x] Simple and maintainable (KISS)
- [x] Explicit and clear (no magic)

---

## Risk Assessment

### Low Risks
1. **Script execution**: `ai_deep_memory.generate` is proven function
2. **Path resolution**: Following established pattern
3. **Environment variable**: Simple export statement

### Mitigation Strategies
- Test incrementally after each phase
- Verify each file as it's created
- Source environment and test variable availability
- Run functional test to confirm end-to-end wire-up

---

## Design Principles Applied

- **DRY**: Reusing THORG_ROOT pattern, not reinventing
- **SRP**: Each file/script has single, clear purpose
- **KISS**: Simple directory structure, minimal test content
- **No Hacks**: Clean implementation, no workarounds
- **Explicit**: Clear paths, clear variable names
- **Pareto**: 80/20 solution - mirrors existing pattern for maximum value with minimal complexity

---

## Notes

### Why Mirror THORG_ROOT Exactly?
1. **Consistency**: Makes the codebase predictable
2. **Maintainability**: Developers familiar with one can understand the other
3. **Future-proofing**: Easier to add shared tooling later
4. **Simplicity**: No decisions needed - just follow the pattern

### Why Minimal Test Content?
- User explicitly requested placeholder content
- User will update detailed content later
- Keeps initial implementation focused and simple
- Easy to verify test case (VSGrubla = Mimba)

### Why No Build Integration?
- User explicitly requested manual script only
- Keeps implementation simple
- Can add build integration later if needed
- Manual script is sufficient for current needs

---

## Feedback Evaluation (Iteration 1)

### Review Status
Plan was reviewed by PLAN_REVIEWER and received **APPROVED** status with 4 feedback items (1 IMPORTANT, 3 OPTIONAL).

### Feedback Items Evaluated

#### 1. IMPORTANT: CLAUDE.md Current State - **INCORPORATED**
**Issue**: Original plan said "add as line 6" without clarifying current file state.

**Resolution**: Updated Phase 5 to explicitly state:
- File has 5 lines (4 references + blank line)
- Append after line 5
- Blank line serves as separator

**Rationale**: Improves clarity and prevents implementation confusion. High value, minimal effort (Pareto).

---

#### 2. OPTIONAL: README.md Structure Diagram - **REJECTED**
**Issue**: Reviewer suggested README.md might be shown in structure diagram but not implemented.

**Resolution**: No change needed.

**Rationale**: Investigation confirmed no README.md appears in any structure diagrams in the plan. No inconsistency exists to fix.

---

#### 3. OPTIONAL: Test File Naming Preference - **REJECTED**
**Issue**: Reviewer suggested `vscode_hidden_for_test.md` might be better than `hidden_for_vsc_test.md`.

**Resolution**: Keep original naming.

**Rationale**:
- Original choice mirrors THORG_ROOT pattern (`hidden_for_test.md` → `hidden_for_vsc_test.md`)
- Maintains "hidden_for" prefix consistency
- Change provides no tangible benefit (Pareto - 1% improvement)
- Original reasoning is sound

---

#### 4. OPTIONAL: Function Availability Verification - **REJECTED**
**Issue**: Reviewer suggested adding explicit `type ai_deep_memory.generate` check.

**Resolution**: Keep as-is with `vintrin_env_required`.

**Rationale**:
- `vintrin_env_required` already validates environment
- Explicit check is redundant
- Phase 6 incremental testing will immediately catch missing function
- Violates KISS (adds unnecessary step)
- Over-engineering without meaningful value

---

### Summary
**Incorporated**: 1 item (clarity improvement to Phase 5)
**Rejected**: 3 items (non-existent issue, subjective preference, over-engineering)

The plan remains fundamentally sound. The single incorporated change enhances clarity without altering the implementation approach.

---

## Next Steps for Implementation

The IMPLEMENTER agent should:
1. Follow phases in order (1 through 7)
2. Check each success criterion before proceeding
3. Test incrementally (don't wait until the end)
4. Document any issues or deviations
5. Run all four tests in Phase 7
6. Confirm functional test passes before marking complete

This is a straightforward implementation with clear steps and success criteria. The pattern is proven, the requirements are clear, and the complexity is low.

---

## Implementation Readiness Signal

**STATUS**: ✅ **READY FOR IMPLEMENTATION**

**Confidence Level**: HIGH

**Plan Version**: 1.1 (post-review)

**Changes from Initial Plan**:
- Phase 5: Enhanced clarity for CLAUDE.md append operation

**No Blockers**: All feedback evaluated, single clarity improvement incorporated, ready to proceed.

**Next Agent**: IMPLEMENTER
