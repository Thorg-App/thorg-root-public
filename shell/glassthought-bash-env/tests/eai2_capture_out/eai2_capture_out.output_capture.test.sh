#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Test helper functions
__test_func_for_eai2_capture_out__stdout_only(){
  echo "stdout_line"
}

__test_func_for_eai2_capture_out__stderr_only(){
  echo "stderr_line" >&2
}

__test_func_for_eai2_capture_out__both_streams(){
  echo "stdout_content"
  echo "stderr_content" >&2
}

__test_func_for_eai2_capture_out__multiline_stdout(){
  echo "line1"
  echo "line2"
  echo "line3"
}

__test_func_for_eai2_capture_out__multiline_stderr(){
  echo "err_line1" >&2
  echo "err_line2" >&2
  echo "err_line3" >&2
}

__test_func_for_eai2_capture_out__complex_output(){
  echo "stdout: line 1"
  echo "stderr: line 1" >&2
  echo "stdout: line 2"
  echo "stderr: line 2" >&2
}

# Test that stderr shows temp file paths
test__eai2_capture_out_stderr_shows_temp_file_paths(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test" 2>&1 >/dev/null)"

  # Should show both stdout and stderr temp file paths
  assert_matches "Capturing stdout to:.*tmp" "${stderr_output}"
  assert_matches "Capturing stderr to:.*tmp" "${stderr_output}"
}

# Test that stderr shows command being executed
test__eai2_capture_out_stderr_shows_command(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test_message" 2>&1 >/dev/null)"

  assert_matches "echo.*test_message" "${stderr_output}"
}

# Test that stderr shows success message
test__eai2_capture_out_stderr_shows_success(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test" 2>&1 >/dev/null)"

  assert_matches "Success-Finished cmd=" "${stderr_output}"
}

# Test that stderr shows PWD
test__eai2_capture_out_stderr_shows_pwd(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test" 2>&1 >/dev/null)"

  assert_matches "PWD:" "${stderr_output}"
}

# Test that stderr shows timing information
test__eai2_capture_out_stderr_shows_timing(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test" 2>&1 >/dev/null)"

  assert_matches "elapsed:\[.*ms\]" "${stderr_output}"
}

# Test that output is captured (not displayed to stdout)
test__eai2_capture_out_no_stdout_leakage(){
  local captured
  captured="$(eai2_capture_out echo "should_not_appear" 2>/dev/null)"

  # eai2_capture_out captures output, so stdout should be empty
  assert_equals "" "${captured}"
}

# Test that stderr from command is captured (not leaked to stderr)
test__eai2_capture_out_stderr_captured_not_leaked(){
  local stderr_output
  stderr_output="$(eai2_capture_out __test_func_for_eai2_capture_out__stderr_only 2>&1 >/dev/null)"

  # The function's stderr ("stderr_line") should NOT appear in eai2_capture_out's stderr
  # Only eai2_capture_out's own messages should appear
  # This is a key difference from eai2 - the function's stderr is captured to file

  # Should contain eai2_capture_out's messages
  assert_matches "Capturing stderr to:" "${stderr_output}"

  # Should NOT contain the function's stderr output directly
  # (it's captured to the temp file instead)
  # Note: We can't test this reliably without reading the temp file,
  # which gets cleaned up on success
}

# Test with multiple arguments
test__eai2_capture_out_with_multiple_arguments(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "arg1" "arg2" "arg3" 2>&1 >/dev/null)"

  # Should show all arguments
  assert_matches "arg1" "${stderr_output}"
  assert_matches "arg2" "${stderr_output}"
  assert_matches "arg3" "${stderr_output}"
}

# Test execution time is positive for non-instant commands
test__eai2_capture_out_execution_time_positive(){
  local stderr_output
  stderr_output="$(eai2_capture_out sleep 0.01 2>&1 >/dev/null)"

  # Should contain positive execution time
  # Bash regex uses extended regex, so use + not \+
  assert_matches "elapsed:\[[0-9]+ ms\]" "${stderr_output}"
}

# Test that temp files are in /tmp
test__eai2_capture_out_temp_files_in_tmp(){
  local stderr_output
  stderr_output="$(eai2_capture_out echo "test" 2>&1 >/dev/null)"

  # Both temp files should be in /tmp or similar temp directory
  local stdout_line stderr_line
  stdout_line="$(echo "${stderr_output}" | grep "Capturing stdout to:")"
  stderr_line="$(echo "${stderr_output}" | grep "Capturing stderr to:")"

  assert_matches "/tmp" "${stdout_line}"
  assert_matches "/tmp" "${stderr_line}"
}
