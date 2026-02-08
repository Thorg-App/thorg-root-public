#!/usr/bin/env bash

# Function under test 'is_piped_in'
# Determines if input is being piped into the function.
#
# 0 - when input is being piped in.
# 1 - when input is not being piped into the command.
#
# Does NOT eat any of the piped in input, only determines
# whether input is being piped in.

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test__is_piped_in__with_piped_input(){
  # Test with echo piping data
  echo "test data" | is_piped_in
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_empty_piped_input(){
  # Test with empty pipe
  echo -n "" | is_piped_in
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_multiline_piped_input(){
  # Test with multiline data
  printf "line1\nline2\nline3" | is_piped_in
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__without_piped_input(){
  # Test without any piped input (run directly)
  is_piped_in
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__is_piped_in__with_command_substitution(){
  # Test that command substitution (not a pipe) returns 1
  result=$(is_piped_in)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__is_piped_in__preserves_piped_data(){
  # Verify that is_piped_in doesn't consume the piped data
  local result
  result=$(echo "test data" | { is_piped_in; cat; })
  local exit_code=$?

  assert_equals "test data" "${result}"
}

test__is_piped_in__with_here_string(){
  # Test with here-string redirection
  is_piped_in <<< "data"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_file_redirect(){
  # Test with file redirection
  local tmpfile="${GT_BASH_ENV:?}/.tmp/test_is_piped_in_$$"
  mkdir -p "$(dirname "${tmpfile}")"
  echo "test content" > "${tmpfile}"

  is_piped_in < "${tmpfile}"
  local exit_code=$?

  rm -f "${tmpfile}"
  assert_equals "0" "${exit_code}"
}

test__is_piped_in__in_pipeline_chain(){
  # Test in middle of pipeline
  echo "data" | is_piped_in | cat
  local pipe_status=("${PIPESTATUS[@]}")

  # First command (echo) should succeed (0)
  assert_equals "0" "${pipe_status[0]}"
  # is_piped_in should detect pipe (0)
  assert_equals "0" "${pipe_status[1]}"
  # cat should succeed (0)
  assert_equals "0" "${pipe_status[2]}"
}

test__is_piped_in__multiple_calls_in_sequence(){
  # Test that multiple sequential calls work correctly
  echo "data" | is_piped_in
  local first_exit=$?

  is_piped_in
  local second_exit=$?

  assert_equals "0" "${first_exit}"
  assert_equals "1" "${second_exit}"
}

test__is_piped_in__with_heredoc(){
  # Test with heredoc (multi-line input document)
  is_piped_in <<EOF
line 1
line 2
line 3
EOF
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_process_substitution(){
  # Test with process substitution <(command)
  is_piped_in < <(echo "data")
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_dev_null_redirect(){
  # Test with /dev/null redirection (should detect as file input)
  is_piped_in < /dev/null
  local exit_code=$?

  # This is debatable - /dev/null is technically a character device
  # but your implementation treats it as "no piped input" (returns 1)
  # Adjust expectation based on desired behavior
  assert_equals "1" "${exit_code}"  # Character device, not regular file
}

test__is_piped_in__with_empty_file(){
  # Test with empty file redirection
  local tmpfile="${GT_BASH_ENV:?}/.tmp/test_is_piped_in_empty_$$"
  mkdir -p "$(dirname "${tmpfile}")"
  touch "${tmpfile}"

  is_piped_in < "${tmpfile}"
  local exit_code=$?

  rm -f "${tmpfile}"
  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_binary_data(){
  # Test with binary data piped in
  printf '\x00\x01\x02\xFF' | is_piped_in
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__is_piped_in__from_subshell(){
  # Test behavior when called from subshell without pipe
  (is_piped_in)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__is_piped_in__with_closed_stdin(){
  # Test with explicitly closed stdin
  (is_piped_in <&-)
  local exit_code=$?

  # Expecting is_piped_in to return 2 (error) since fstat on closed fd fails
  # and then our framework to rethrow which should lead to _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"  # Expect error on closed stdin
}

test__is_piped_in__chained_with_tee(){
  # Test when used with tee (stdin from pipe, also writing to file)
  local tmpfile="${GT_BASH_ENV:?}/.tmp/test_is_piped_in_tee_$$"
  mkdir -p "$(dirname "${tmpfile}")"

  echo "data" | tee "${tmpfile}" | is_piped_in
  local exit_code=$?

  rm -f "${tmpfile}"
  assert_equals "0" "${exit_code}"
}

test__is_piped_in__with_large_input(){
  # Test with large amount of piped data (ensure no buffer issues)
  yes "data" | head -n 10000 | is_piped_in
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}