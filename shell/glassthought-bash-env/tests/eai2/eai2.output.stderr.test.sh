#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Tests focused on eai2's stderr output (formatting, timing, debug info)

# Test helper functions
__test_func_for_eai2__simple_echo(){
  echo "stdout_output"
}

__test_func_for_eai2__stderr_only(){
  echo "stderr_output" >&2
}

__test_func_for_eai2__both_outputs(){
  echo "stdout_line"
  echo "stderr_line" >&2
}

# Test that eai2 outputs PWD to stderr
test__eai2_stderr_shows_pwd(){
  local stderr_output
  stderr_output="$(eai2 echo "test_message" 2>&1 >/dev/null)"

  # Should contain PWD in the output
  assert_matches "PWD:" "${stderr_output}"
}

# Test that eai2 shows the command being run
test__eai2_stderr_shows_running_command(){
  local stderr_output
  stderr_output="$(eai2 echo "test_message" 2>&1 >/dev/null)"

  # Should contain "Starting:" with the command
  assert_matches "echo.*test_message" "${stderr_output}"
}

# Test that eai2 shows success message after command completes
test__eai2_stderr_shows_success_message(){
  local stderr_output
  stderr_output="$(eai2 __test_func_for_eai2__simple_echo 2>&1 >/dev/null)"

  # Should contain success indicator (✅) and "Finished cmd="
  assert_matches "Finished cmd=" "${stderr_output}"
}

## Test that eai2 shows execution time
#test__eai2_stderr_shows_execution_time(){
#  local stderr_output
#  stderr_output="$(eai2 echo "timing_test" 2>&1 >/dev/null)"
#
#  # Should contain execution time in milliseconds format [XXXms]
#  assert_matches "\[[0-9]\+ms\]" "${stderr_output}"
#}

# Test that eai2 shows PID information
test__eai2_stderr_shows_pid_info(){
  local stderr_output
  stderr_output="$(eai2 echo "pid_test" 2>&1 >/dev/null)"

  # Should contain $$ and BASHPID in the new format: [$$:123/456]
  # Verify using grep since assert_matches may have regex compatibility issues
  echo "${stderr_output}" | grep -q '\$\$:[0-9]\+/[0-9]\+' || fail "PID format not found in output"
}

# Test that eai2 preserves function stderr output
test__eai2_stderr_preserves_function_stderr(){
  local combined_output
  combined_output="$(eai2 __test_func_for_eai2__stderr_only 2>&1 >/dev/null)"

  # Should contain the function's stderr output
  assert_matches "stderr_output" "${combined_output}"
}

# Test that eai2 handles both stdout and stderr from function
test__eai2_stderr_with_both_streams(){
  local stderr_combined
  stderr_combined="$(eai2 __test_func_for_eai2__both_outputs 2>&1 >/dev/null)"

  # Should contain the function's stderr output
  assert_matches "stderr_line" "${stderr_combined}"
}

# Test that eai2 output includes quoted arguments correctly
test__eai2_stderr_shows_quoted_arguments(){
  local stderr_output
  stderr_output="$(eai2 echo "arg with spaces" 2>&1 >/dev/null)"

  # Should show the argument
  assert_matches "arg with spaces" "${stderr_output}"
}

# Test output format with multiple arguments
test__eai2_stderr_with_multiple_arguments(){
  local stderr_output
  stderr_output="$(eai2 echo "arg1" "arg2" "arg3" 2>&1 >/dev/null)"

  # Should show all arguments in the command display
  assert_matches "arg1" "${stderr_output}"
  assert_matches "arg2" "${stderr_output}"
  assert_matches "arg3" "${stderr_output}"
}

# Test that execution time is always positive for non-instant commands
test__eai2_stderr_execution_time_is_positive(){
  local stderr_output
  stderr_output="$(eai2 sleep 0.01 2>&1 >/dev/null)"

  # Extract the milliseconds value - new format: "elapsed:[XXX ms]"
  local ms_value
  ms_value="$(echo "${stderr_output}" | grep -o 'elapsed:\[[0-9]\+ ms\]' | grep -o '[0-9]\+')"

  # Should be a positive number
  [[ "${ms_value}" -gt 0 ]] || assert_fail "Execution time should be positive, got: ${ms_value}"
}

# Test that eai2 shows working directory at beginning and end
test__eai2_stderr_shows_pwd_twice(){
  local stderr_output
  stderr_output="$(eai2 echo "pwd_test" 2>&1 >/dev/null)"

  # New format shows working directory info in both Starting and Finished lines
  # "Starting:" has "in [path]" and "Finished" has "PWD:[path]"
  assert_matches "in \[.*\]" "${stderr_output}"
  assert_matches "PWD:\[.*\]" "${stderr_output}"
}
