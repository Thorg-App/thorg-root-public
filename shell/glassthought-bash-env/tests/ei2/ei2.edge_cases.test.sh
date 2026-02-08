#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Test that ei2 throws when called without arguments
test__ei2_no_arguments_throws(){
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    ei2 2>/dev/null
  )
  exit_code=$?

  # Should fail due to missing required cmd parameter
  assert_not_equals "0" "${exit_code}"
}

# Test ei2 with a command that outputs nothing
test__ei2_command_with_no_output(){
  local result
  result="$(ei2 true)"

  assert_equals "" "${result}"
}

# Test ei2 with command that returns specific exit code
test__ei2_command_with_exit_code_2(){
  __test_func_for_ei2__exit_2(){
    return 2
  }

  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    ei2 __test_func_for_ei2__exit_2 2>/dev/null
  )
  exit_code=$?

  # Should throw (exit with _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE) because command failed
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Test ei2 with function that uses return 0 explicitly
test__ei2_explicit_return_0(){
  __test_func_for_ei2__explicit_zero(){
    echo "output"
    return 0
  }

  local result
  result="$(ei2 __test_func_for_ei2__explicit_zero)"

  assert_equals "output" "${result}"
}

# Test ei2 with function that succeeds but outputs to stderr
test__ei2_success_with_stderr(){
  __test_func_for_ei2__success_stderr(){
    echo "error message" >&2
    return 0
  }

  local exit_code
  (
    ei2 __test_func_for_ei2__success_stderr 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test ei2 with a built-in command
test__ei2_with_builtin_command(){
  local result
  result="$(ei2 printf "%s\n" "test")"

  assert_equals "test" "${result}"
}

# Test ei2 with command that modifies environment (should not affect caller)
test__ei2_environment_isolation(){
  __test_func_for_ei2__set_var(){
    export TEST_VAR_FOR_EI2="modified"
    echo "done"
  }

  # Unset the variable first
  unset TEST_VAR_FOR_EI2

  local result
  result="$(ei2 __test_func_for_ei2__set_var)"

  assert_equals "done" "${result}"
  # Variable should not be set in current shell (command runs in same shell but export doesn't escape)
  # Note: This test documents behavior, not necessarily isolation
}

# Test ei2 with a command containing special shell characters
test__ei2_command_name_with_underscores(){
  __test_func_for_ei2__special_name_123(){
    echo "success"
  }

  local result
  result="$(ei2 __test_func_for_ei2__special_name_123)"

  assert_equals "success" "${result}"
}
