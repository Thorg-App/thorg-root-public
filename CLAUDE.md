
<file name="1_high_level.md">
## Project Overview

Thorg is a Personal Knowledge Management (PKM) tool similar to Dendron & Obsidian. It's a local-first application that allows users to manage their personal knowledge.

## Repository Structure

The repository is organized as a monorepo with several key components:

- `/source/libraries/kotlin-mp/` - Kotlin MultiPlatform libraries (server backing the extension and core logic).
- `/source/app/thorg-vscode/` - VSCode extension in Typescript.
- `/dendron_notes/thorg-vault` - Project documentation as Dendron notes

## Operating Systems
All Desktop Operating Systems: Windows, MacOS, Linux.

## Notes
- <IMPORTANT>Anchor Points: @AnchorPoint("anchor_point.ID") - Keep exact same ID when moving/modifying code (only delete when code fully removed)</IMPORTANT>

## High level principles
### Light Client & Push logic down to the lowest allowed layer
VSCode TS → VSCode-agnostic → thorg-server → KMP libraries → asgard libraries → commonMain

### Library Dependency Constraints
**Allowed:**
- ✅ `thorg` → `asgard`
- ✅ `NodeJS` → `Shared`

**Not Allowed:**
- ❌ `asgard` → `thorg` (asgard must NOT depend on thorg)
- ❌ `Shared` → `NodeJS` (Shared modules must NOT depend on NodeJS)

- `KotlinJS` is only consumed by `thorg-vscode`
  - Changes to KotlinJS package names/structure only need to coordinate with thorg-vscode
  - No external consumers or backward compatibility concerns for JS outpu

### Model Layer for Business Logic
Most new business logic should live in the **model** layer (`kernel/itnernalApi/` interfaces, `kernel/impl/internalApi/` implementations). Controllers in `controller/` are **thin wrappers** that route HTTP requests to model methods via `thorgKernel.api.*`.
</file name="1_high_level.md">

<file name="2_principles.md">
## Common Principles
### DRY (Don't Repeat Yourself) - HIGH IMPORTANCE
- Avoid knowledge duplication by abstracting common logic into clearly named functions and classes
- Every piece of knowledge must have a **SINGLE** representation within a system
- Abstract common patterns rather than copying code

### Follow SOLID Principles
- Follow all SOLID principles in design decisions
- Emphasize composition and clear interfaces

#### Especially: Single Responsibility Principle (SRP) - HIGH IMPORTANCE
- **Classes**: Should have ONE reason to change (one responsibility)
- **Functions/Methods**: Should do ONE thing, and do it well
- Makes code easier to understand and maintain

### Be Explicit
- Obvious code is good code
- Don't use `Pair`, `Triple` - create descriptive `data class` instead
- Clear naming over clever code
- Explicit is better than implicit

### KISS (Keep It Simple)
- Simple is GOOD, complex is BAD
    - Simple means straightforward.
    - Does NOT mean HACKS, **NEVER HACK**.
- Do NOT over-engineer
- Unused code is NOT good
- Apply **Pareto's Principle** (80/20)
- Scoped down and focused is good

### NO-Unsupervised Hacks
- Hacks are BAD
- **IF** you ever find yourself doing something that feels hacky you are NOT allowed to do it without **Explicit Human Approval**

## Code Organization
### Keep Cognitive Load Down
- Critical priority: minimize cognitive load
- Extract/abstract OR inline/simplify as appropriate
- Decide case-by-case for maximum clarity
- Balance abstraction vs simplicity

### Composition Over Inheritance
- USE **COMPOSITION** over **INHERITANCE** everywhere (including test code)
- Avoid inheritance hierarchies

### Anchor Points
- Use `@AnchorPoint("anchor_point.ID")` to mark important code locations
- **Keep exact same ID** when moving/modifying code
- Only delete when code is fully removed

### Manual Dependency Injection
- Constructor injection only.
- No singleton pattern.
- Instead of Singletons: Single instances via top-level wire-up.

### Favor Immutability
- Use immutable data structures by default
- Pass values as parameters, return new values
- Prevents race conditions, ensures pure functions

### Resource Management
- Proper resource disposal (files, sockets, connections, etc..).
- No resource leaks.
- No memory leaks.

## Tests and User Behavior are King
- As part of testing write tests to capture User Behavior (not just mock unit tests)
- Do not remove pre-existing or adjust user behavior tests WITHOUT explicit approval from a human.

## Documentation and Comments
- Code explains **WHAT** & **HOW**; comments explain **WHY**.
  - **Exception**: WHAT comments are expected for cryptic/non-intuitive APIs.
```bash
    # [git add --intent-to-add]: records untracked files in the index with empty content,
    # making them visible to `git diff` without staging their contents.
    git add --intent-to-add .
```
- **KDoc/TSDoc**: succinct and clear, not verbose.
- Keep related docs up-to-date: `CLAUDE.md`, deep memories, `thorg://notes/XXX`.
  - Make sure you follow the pattern of proper CLAUDE.md (generated from auto_load, or written directly).
- Preserve `anchor_points.XXX` identifiers as you modify code.
</file name="2_principles.md">

<file name="3_security_guidelines.md">
### Security Guidelines
- **Never roll your own security implementations**: Use battle-tested cryptographic libraries
- **Sanitize inputs**: Always validate and sanitize user inputs
- **No sensitive data in logs**: Use structured logging to redact sensitive values
</file name="3_security_guidelines.md">

<file name="4_thorg_notes.md">
## Thorg Notes for Documentation 💡

Code references notes via `[title](thorg://notes/<NOTE_ID>)` links. Notes are at `${THORG_ROOT}/dendron_notes/thorg-vault/*.md`.

### Accessing Notes

**By ID:**
```bash
rg -l -g "*.md" "id:.*${NOTE_ID}" ${THORG_ROOT}/dendron_notes/thorg-vault | xargs cat
```

**By name:** `cat ${THORG_ROOT}/dendron_notes/thorg-vault/${note_exact_name}.md`

**Search:** Use ripgrep on the vault directory.

### Note Structure

- **Wiki links:** `[[note_name]]` or `![[transcluded_note]]`
- **Anchor points:** `ap:` in frontmatter — searchable markers linking notes to code.
  - Anchor points format `anchor_point.UUID.E`/`ap.UUID.E` (older APs do not have `.E` suffix)
  - References to anchor points from code: When AP has extra prefix such as `ref.` in `ref.anchor_point.UUID.E`, that is a **reference-to** `anchor_point.UUID.E` and NOT the anchor point itself.

### Maintenance

When updating code with note references, update related notes. Keep documentation SUCCINCT² — focus on relationships and high-level concepts; low-level details should be discoverable via AnchorPoints.
</file name="4_thorg_notes.md">

<file name="5_ticket_usage.md">
This project uses a CLI ticket system=[tk] for task management.
USE tk to manage tasks outside of your current session.
USE tk to create new ticket for follow up items.
USE tk to close tickets for completed tasks.
<tk help>
tk - minimal ticket system with dependency tracking

Usage: tk <command> [args]

Commands:
  create [title] [options] Create ticket, prints ID
    -d, --description      Description text
    --design               Design notes
    --acceptance           Acceptance criteria
    -t, --type             Type (bug|feature|task|epic|chore) [default: task]
    -p, --priority         Priority 0-4, 0=highest [default: 2]
    -a, --assignee         Assignee
    --external-ref         External reference (e.g., gh-123, JIRA-456)
    --parent               Parent ticket ID
    --tags                 Comma-separated tags (e.g., --tags ui,backend,urgent)
  start <id>               Set status to in_progress
  close <id>               Set status to closed
  reopen <id>              Set status to open
  status <id> <status>     Update status (open|in_progress|closed)
  dep <id> <dep-id>        Add dependency (id depends on dep-id)
  dep tree [--full] <id>   Show dependency tree (--full disables dedup)
  dep cycle                Find dependency cycles in open tickets
  undep <id> <dep-id>      Remove dependency
  link <id> <id> [id...]   Link tickets together (symmetric)
  unlink <id> <target-id>  Remove link between tickets
  ls|list [--status=X] [-a X] [-T X]   List tickets
  ready [-a X] [-T X]      List open/in-progress tickets with deps resolved
  blocked [-a X] [-T X]    List open/in-progress tickets with unresolved deps
  closed [--limit=N] [-a X] [-T X] List recently closed tickets (default 20, by mtime)
  show <id>                Display ticket
  edit <id>                Open ticket in $EDITOR
  add-note <id> [text]     Append timestamped note (or pipe via stdin)
  query [jq-filter]        Output tickets as JSON, optionally filtered
  migrate-beads            Import tickets from .beads/issues.jsonl

Tickets stored as markdown files in .tickets/
Supports partial ID matching (e.g., 'tk show 5c4' matches 'nw-5c46')
</tk help>

</file name="5_ticket_usage.md">

<file name="8_claude_md.md">
### CLAUDE.md - updates
- `CLAUDE.md` is generated. DO NOT edit `CLAUDE.md` directly.
- `claude_md.generate.all_thorg` uses `$PWD/ai_input/memory/auto_load` files to generate the `CLAUDE.md`.
- To update CLAUDE.md (do when auto_load files need updates)
  - EDIT: `$PWD/ai_input/memory/auto_load` files
  - RE-RUN: `claude_md.generate.all_thorg`.

</file name="8_claude_md.md">

<file name="9_generated_pointers_to_deep_memories.md">
<deep_memory_pointers>
## DEEP MEMORIES TO READ - WHEN NEEDED

- READ_AS_NEEDED: These are pointer to deeper memory files that you should read when the need arises.
- KEEP_MEMORY_UP_TO_DATE: IF you are making modifications to areas of the code that relates to the description of a deep memory, THEN: You MUST update the relevant deep memory file.

| File | Description |
|------|-------------|
| ${THORG_ROOT}/ai_input/memory/deep/dont_log_and_throw.md | Do NOT log and throw. The only exception is top most layer. |
| ${THORG_ROOT}/ai_input/memory/deep/dont_use_blind_delays.md | Never use blind delays, even in tests. Use await mechanisms or polling instead. Only delay to prevent tight loops in continuous operations. |
| ${THORG_ROOT}/ai_input/memory/deep/favor_semi_functional_programming_avoid_manual_loops.md | Prefer functional operations over manual loops with index tracking |
| ${THORG_ROOT}/ai_input/memory/deep/hidden_for_test.md | This file let's you know what is 'Prabla' |
| ${THORG_ROOT}/ai_input/memory/deep/how_to_call_thorg_server_from_cli.md | How to call thorg server from CLI. |
| ${THORG_ROOT}/ai_input/memory/deep/how_to_generate_deep_memory.md | How to create, update, and regenerate deep memories for Claude context management. |
| ${THORG_ROOT}/ai_input/memory/deep/how_to_run_thorg_server.md | How to run thorg-server (separately from visual studio code). |
| ${THORG_ROOT}/ai_input/memory/deep/how_to_update_claude_md.md | How to update CLAUDE.md files: generated (via auto_load) vs ad-hoc (direct edit). |
| ${THORG_ROOT}/ai_input/memory/deep/in_tests__aim-for-one-assert-per-test-block.md | Structure tests with separate `it` blocks for each assertion. Use describe to group. Self-documenting. |
| ${THORG_ROOT}/ai_input/memory/deep/in_tests__avoid_duplicate_given_when.md.md | In tests: Use GIVEN/WHEN/THEN (with AND for branching) when writing tests. Avoid duplicating GIVEN or WHEN statements. |
| ${THORG_ROOT}/ai_input/memory/deep/in_tests__be_DRY_by_using_data_driven_tests.md | In tests DRY by using data-driven tests to eliminate code duplication. |
| ${THORG_ROOT}/ai_input/memory/deep/in_tests__fail_hard_never_mask.md | DO not skip individual tests. Tests must fail explicitly when dependency, setup or configuration is missing. NEVER write code that silently degrades or skips individual test functionality. Only entire test class is allowed to be enabled/disabled based on environment. NOT individual tests. |
| ${THORG_ROOT}/ai_input/memory/deep/operational_messages_use_brackets_for_values.md | Delineate values with brackets ([]) in operational messages. In production, use strongly typed [Val] classes—don't embed values in strings. |
| ${THORG_ROOT}/ai_input/memory/deep/prefer_robustness_over_micro_optimization.md | Same Big-O, simpler wins—don't trade robustness for constant factors. |
| ${THORG_ROOT}/ai_input/memory/deep/principles__prioritize_DRY_over_KISS.md | If there is contention between DRY (Don't Repeat Yourself) and KISS (Keep It Simple, Stupid), prioritize: DRY. |
| ${THORG_ROOT}/ai_input/memory/deep/val_type_in_out_logging_are_value_specific.md | 'ValType' in Out logging is VERY specific, and must logically fit. |

</deep_memory_pointers>

</file name="9_generated_pointers_to_deep_memories.md">
