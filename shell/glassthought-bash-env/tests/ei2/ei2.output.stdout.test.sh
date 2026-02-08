#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that outputs to stdout
__test_func_for_ei2__stdout_only(){
  echo "stdout output"
}

# Helper function that outputs multiple lines to stdout
__test_func_for_ei2__stdout_multiline(){
  echo "line1"
  echo "line2"
  echo "line3"
}

# Test that ei2 captures stdout properly
test__ei2_captures_stdout(){
  local result
  result="$(ei2 __test_func_for_ei2__stdout_only)"

  assert_equals "stdout output" "${result}"
}

# Test that ei2 captures multiline stdout
test__ei2_captures_multiline_stdout(){
  local result
  result="$(ei2 __test_func_for_ei2__stdout_multiline)"

  local expected=$'line1\nline2\nline3'
  assert_equals "${expected}" "${result}"
}

# Test that ei2 preserves stdout with echo command
test__ei2_echo_simple_string(){
  local result
  result="$(ei2 echo "test string")"

  assert_equals "test string" "${result}"
}

# Test that ei2 preserves stdout with printf
test__ei2_printf_output(){
  local result
  result="$(ei2 printf "formatted: %s" "value")"

  assert_equals "formatted: value" "${result}"
}

# Test that ei2 handles empty stdout
test__ei2_empty_stdout(){
  __test_func_for_ei2__no_output(){
    :
  }

  local result
  result="$(ei2 __test_func_for_ei2__no_output)"

  assert_equals "" "${result}"
}

# Test that ei2 preserves special characters in output
test__ei2_special_chars_in_output(){
  local result
  result="$(ei2 echo '$VAR *special* chars?')"

  assert_equals '$VAR *special* chars?' "${result}"
}

# Test that ei2 works in a pipeline
test__ei2_in_pipeline(){
  local result
  result="$(ei2 echo "hello world" | grep -o "world")"

  assert_equals "world" "${result}"
}
