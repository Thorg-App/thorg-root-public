# Implementation Plan: Adjust Release Script for Docker

## Task Understanding

**What am I building**: Modifying the pre-release test script to be Docker-aware for git verification.

**What does "done" look like**: The script skips remote git interactions in Docker and allows branch override via user prompt.

## Plan

**Goal**: Make git verification Docker-aware and add branch override prompt.

**Steps**:
- [x] Step 1: Read and understand current script
- [x] Step 2: Replace git verification block with inline Docker-aware logic
- [x] Step 3: Commit changes so working directory is clean for testing
- [x] Step 4: Run script in Docker to verify git verification passes
- [x] Step 5: Update PUBLIC.md and PRIVATE.md

## Review Feedback Applied
- [x] Fix 1: Removed `ei2`/`eai2` wrappers from conditional checks in steps 1 and 4 (dead code: wrappers throw on failure so custom error messages were unreachable)
- [x] Fix 2: Auto-accept branch override in Docker (non-interactive containers cannot use `cli.ask_yes_or_no`)
- [x] Verified syntax with `bash -n`

## Current Status
COMPLETED (review feedback applied)

## Decisions Made
- Replaced the single function call with 4 numbered inline checks (clean, fetch, branch, sync)
- Removed `ei2`/`eai2` from conditional checks (steps 1 and 4) -- they call `throw` on failure making if-body error messages unreachable
- Kept `ei2` for non-conditional usages (fetch, default_branch, current_branch) -- correct usage where we want throw-on-failure
- Docker auto-accepts branch override with a WARNING log instead of prompting via `cli.ask_yes_or_no`
- Used bracket notation `[value]` for logged values per project conventions
