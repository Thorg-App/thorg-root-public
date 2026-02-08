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
