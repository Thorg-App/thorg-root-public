#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that returns zero for testing ei2 success handling
__test_func_for_ei2__returns_zero(){
  echo "this function=[__test_func_for_ei2__returns_zero] is going to return=0" >&2
  return 0
}

# Helper function that returns non-zero for testing ei2 failure handling
__test_func_for_ei2__returns_non_zero(){
  echo "this function=[__test_func_for_ei2__returns_non_zero] is going to return=1" >&2
  return 1
}

# Basic happy case: ei2 executes a simple command successfully
test__ei2_basic_happy_case(){
  assert_equals "1" "$(ei2 echo 1)"
}

# Test that ei2 properly handles successful execution and returns exit code 0
test__ei2_success_exit_code(){
  # Save original interrupt behavior
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"

  # Set interrupt mode to exit instead of sending SIGINT for testing
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local exit_code
  (
    ei2 __test_func_for_ei2__returns_zero
  )
  exit_code=$?

  # Restore original interrupt mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # Assert that ei2 exited with code 0 indicating success
  assert_equals "0" "${exit_code}"
}

# Test that ei2 properly handles function failure and throws
test__ei2_failure_handling(){
  # Save original interrupt behavior
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"

  # Set interrupt mode to exit instead of sending SIGINT for testing
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  # Test that ei2 exits with code 1 when function fails
  # Using a subshell to capture the exit code without killing the test
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    ei2 __test_func_for_ei2__returns_non_zero 2>/dev/null
  )
  exit_code=$?

  # Restore original interrupt mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # Assert that ei2 exited with code 1 indicating failure
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Test that ei2 captures stdout from the executed command
test__ei2_captures_stdout(){
  local result
  result="$(ei2 echo "test output")"

  assert_equals "test output" "${result}"
}

# Test that ei2 works with true command
test__ei2_with_true_command(){
  local exit_code
  (
    ei2 true
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test that ei2 fails with false command
test__ei2_with_false_command(){
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    ei2 false 2>/dev/null
  )
  exit_code=$?

  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}
