#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that outputs to stderr
__test_func_for_ei2__stderr_only(){
  echo "stderr output" >&2
}

# Helper function that outputs to both stdout and stderr
__test_func_for_ei2__both_streams(){
  echo "stdout line"
  echo "stderr line" >&2
}

# Test that ei2 allows stderr to pass through
test__ei2_stderr_passes_through(){
  local stderr_output
  stderr_output="$(ei2 __test_func_for_ei2__stderr_only 2>&1)"

  assert_equals "stderr output" "${stderr_output}"
}

# Test that ei2 separates stdout and stderr properly
test__ei2_separates_stdout_and_stderr(){
  local stdout_output
  stdout_output="$(ei2 __test_func_for_ei2__both_streams 2>/dev/null)"

  assert_equals "stdout line" "${stdout_output}"
}

# Test that stderr is available when captured separately
test__ei2_stderr_can_be_captured_separately(){
  local stderr_output
  stderr_output="$(ei2 __test_func_for_ei2__both_streams 2>&1 >/dev/null)"

  assert_equals "stderr line" "${stderr_output}"
}

# Test that both streams can be captured together
test__ei2_both_streams_together(){
  local combined_output
  combined_output="$(ei2 __test_func_for_ei2__both_streams 2>&1)"

  assert_matches "stdout line" "${combined_output}"
  assert_matches "stderr line" "${combined_output}"
}
