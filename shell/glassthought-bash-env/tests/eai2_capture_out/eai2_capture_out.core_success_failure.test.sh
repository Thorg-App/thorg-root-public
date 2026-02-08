#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Test helper functions
__test_func_for_eai2_capture_out__returns_zero(){
  echo "this function=[__test_func_for_eai2_capture_out__returns_zero] is going to return=0" >&2
  return 0
}

__test_func_for_eai2_capture_out__returns_non_zero(){
  echo "this function=[__test_func_for_eai2_capture_out__returns_non_zero] is going to return=1" >&2
  return 1
}

__test_func_for_eai2_capture_out__with_output(){
  echo "stdout_output"
  echo "stderr_output" >&2
  return 0
}

# Test basic success case
test__eai2_capture_out_success_exit_code(){
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local exit_code
  (
    eai2_capture_out __test_func_for_eai2_capture_out__returns_zero 2>/dev/null
  )
  exit_code=$?

  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  assert_equals "0" "${exit_code}"
}

# Test failure handling
test__eai2_capture_out_failure_handling(){
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2_capture_out __test_func_for_eai2_capture_out__returns_non_zero 2>/dev/null
  )
  exit_code=$?

  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Test with simple echo command
test__eai2_capture_out_basic_happy_case(){
  local exit_code
  (
    eai2_capture_out echo "test_output" 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}
