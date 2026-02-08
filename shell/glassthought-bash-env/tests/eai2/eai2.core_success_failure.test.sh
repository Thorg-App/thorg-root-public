#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Correct example of a bash unit test.
test__eai2_basic_happy_case(){
  assert_equals "1" "$(eai2 echo 1 2>/dev/null)"
}

# Helper function that returns non-zero for testing eai2 failure handling
__test_func_for_eai2__returns_non_zero(){
  echo "this function=[__test_func_for_eai2__returns_non_zero] is going to return=1" >&2
  return 1
}

__test_func_for_eai2__returns_zero(){
  echo "this function=[__test_func_for_eai2__returns_zero] is going to return=0" >&2
  return 0
}

test__eai2_success_exit_code(){
  # Save original interrupt behavior
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"

  # Set interrupt mode to exit instead of sending SIGINT for testing
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local exit_code
  (
    eai2 __test_func_for_eai2__returns_zero  2>/dev/null
  )
  exit_code=$?

  # Restore original interrupt mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # Assert that eai2 exited with code 0 indicating success
  assert_equals "0" "${exit_code}"
}

# Test that eai2 properly handles function failure and interrupts
test__eai2_failure_handling(){
  # Save original interrupt behavior
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"

  # Set interrupt mode to exit instead of sending SIGINT for testing
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  # Test that eai2 exits with code 1 when function fails
  # Using a subshell to capture the exit code without killing the test
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2 __test_func_for_eai2__returns_non_zero 2>/dev/null
  )
  exit_code=$?

  # Restore original interrupt mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # Assert that eai2 exited with code 1 indicating failure
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}
