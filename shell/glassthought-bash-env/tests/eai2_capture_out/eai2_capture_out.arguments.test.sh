#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Test with no arguments
test__eai2_capture_out_no_arguments(){
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2_capture_out 2>/dev/null
  )
  exit_code=$?

  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # Should fail due to missing required cmd parameter
  # Bash parameter expansion ${1:?cmd} exits with code 1, not the interrupt exit code
  assert_equals "1" "${exit_code}"
}

# Test with single argument
test__eai2_capture_out_single_argument(){
  local exit_code
  (
    eai2_capture_out echo 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test with multiple arguments
test__eai2_capture_out_multiple_arguments(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "arg1" "arg2" "arg3" 2>&1 >/dev/null)"

  # Should show all arguments in the Starting message
  assert_matches "arg1.*arg2.*arg3" "${stderr_output}"
}

# Test with special characters in arguments
test__eai2_capture_out_special_chars_in_arguments(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "arg with spaces" 2>&1 >/dev/null)"

  assert_matches "arg with spaces" "${stderr_output}"
}

# Test with quoted arguments
test__eai2_capture_out_quoted_arguments(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "'single quotes'" 2>&1 >/dev/null)"

  # The argument should appear in the output
  assert_matches "single quotes" "${stderr_output}"
}

# Test with empty string argument
test__eai2_capture_out_empty_string_argument(){
  local exit_code
  (
    eai2_capture_out echo "" 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test with arguments containing special shell characters
test__eai2_capture_out_special_shell_chars(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo '$VAR' 2>&1 >/dev/null)"

  # Should handle $ without expansion
  assert_matches '\$VAR' "${stderr_output}"
}

# Test with many arguments
test__eai2_capture_out_many_arguments(){
  local exit_code
  (
    eai2_capture_out echo "a" "b" "c" "d" "e" "f" "g" "h" 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test argument quoting in ${*@Q} format
test__eai2_capture_out_shows_quoted_args(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test arg" 2>&1 >/dev/null)"

  # Should show the command with arguments
  # The exact quoting format depends on ${*@Q}
  assert_matches "echo" "${stderr_output}"
  assert_matches "test arg" "${stderr_output}"
}
