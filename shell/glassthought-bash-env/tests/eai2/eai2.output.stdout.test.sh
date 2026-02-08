#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Tests focused on eai2's stdout preservation (ensuring clean output)

# Test helper functions for stdout testing
__test_func_for_eai2__simple_stdout(){
  echo "stdout_output"
}

__test_func_for_eai2__multiline_basic(){
  echo "line1"
  echo "line2"
  echo "line3"
  echo "line4"
}

__test_func_for_eai2__multiple_spaces(){
  echo "line1  line1a"
  echo "line2    line2a"
}

__test_func_for_eai2__with_tabs(){
  echo $'line1\twith\ttabs'
  echo $'line2\t\tmultiple\ttabs'
}

__test_func_for_eai2__trailing_spaces(){
  echo "line1    "
  echo "line2      "
}

__test_func_for_eai2__mixed_whitespace(){
  echo $'line1\tmixed \t spaces\tand\ttabs'
  echo $'line2  \tspaces\tthen\ttabs'
}

__test_func_for_eai2__stdout_and_stderr(){
  echo "stdout_line"
  echo "stderr_line" >&2
}

# Test that eai2 stdout is preserved correctly
test__eai2_stdout_single_line_preserved(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__simple_stdout 2>/dev/null)"

  assert_equals "stdout_output" "${stdout_output}"
}

# Test that eai2 preserves basic multiline stdout
test__eai2_stdout_preserves_multiline(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__multiline_basic 2>/dev/null)"

  local expected="line1
line2
line3
line4"

  assert_equals "${expected}" "${stdout_output}"
}

# Test that eai2 preserves multiple consecutive spaces
test__eai2_stdout_preserves_multiple_spaces(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__multiple_spaces 2>/dev/null)"

  local expected="line1  line1a
line2    line2a"

  assert_equals "${expected}" "${stdout_output}"
}

# Test that eai2 preserves tab characters
test__eai2_stdout_preserves_tabs(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__with_tabs 2>/dev/null)"

  local expected="line1	with	tabs
line2		multiple	tabs"

  assert_equals "${expected}" "${stdout_output}"
}

# Test that eai2 preserves trailing spaces
test__eai2_stdout_preserves_trailing_spaces(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__trailing_spaces 2>/dev/null)"

  local expected
  expected="$(printf "line1    \nline2      ")"

  assert_equals "${expected}" "${stdout_output}"
}

# Test that eai2 preserves mixed tabs and spaces
test__eai2_stdout_preserves_mixed_whitespace(){
  local stdout_output
  stdout_output="$(eai2 __test_func_for_eai2__mixed_whitespace 2>/dev/null)"

  local expected="line1	mixed 	 spaces	and	tabs
line2  	spaces	then	tabs"

  assert_equals "${expected}" "${stdout_output}"
}

# Test that eai2 only outputs function's stdout when stderr is redirected
test__eai2_stdout_clean_when_stderr_redirected(){
  local stdout_only
  stdout_only="$(eai2 __test_func_for_eai2__stdout_and_stderr 2>/dev/null)"

  # Should only contain stdout, no eai2 formatting or stderr
  assert_equals "stdout_line" "${stdout_only}"
}

# Test that eai2 stdout has no contamination from timing info
test__eai2_stdout_no_timing_contamination(){
  local stdout_output
  stdout_output="$(eai2 echo "clean_output" 2>/dev/null)"

  # Should be exactly the output, no milliseconds or other metadata
  assert_equals "clean_output" "${stdout_output}"

  # Should NOT contain any timing markers
  if echo "${stdout_output}" | grep -q "ms"; then
    assert_fail "stdout contains timing information: ${stdout_output}"
  fi
}

# Test that eai2 stdout has no contamination from PID info
test__eai2_stdout_no_pid_contamination(){
  local stdout_output
  stdout_output="$(eai2 echo "clean_output" 2>/dev/null)"

  # Should be exactly the output, no PID info
  assert_equals "clean_output" "${stdout_output}"

  # Should NOT contain PID markers
  if echo "${stdout_output}" | grep -q "BASHPID"; then
    assert_fail "stdout contains PID information: ${stdout_output}"
  fi
}

# Test that eai2 stdout works correctly for piping
test__eai2_stdout_pipeable(){
  local piped_result
  piped_result="$(eai2 echo "test" 2>/dev/null | tr 'a-z' 'A-Z')"

  assert_equals "TEST" "${piped_result}"
}

# Test that eai2 stdout works correctly for variable assignment
test__eai2_stdout_variable_assignment(){
  local captured
  captured="$(eai2 echo "value123" 2>/dev/null)"

  assert_equals "value123" "${captured}"

  # Ensure it's actually usable in comparisons
  if [[ "${captured}" != "value123" ]]; then
    assert_fail "Captured value doesn't match in comparison: ${captured}"
  fi
}
