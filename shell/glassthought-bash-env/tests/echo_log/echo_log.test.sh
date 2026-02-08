# Test helper functions
setUp() {
  # Create temporary files for capturing output
  STDOUT_FILE=$(make_tmp_file)
  STDERR_FILE=$(make_tmp_file)
  # Save original GT_INDENT_OFFSET
  ORIGINAL_GT_INDENT_OFFSET="${GT_INDENT_OFFSET}"
  # Ensure GT_INDENT_OFFSET is set for tests
  export GT_INDENT_OFFSET=${GT_INDENT_OFFSET:-1}
}

tearDown() {
  # Clean up temporary files
  rm -f "$STDOUT_FILE" "$STDERR_FILE"
  # Restore original GT_INDENT_OFFSET
  export GT_INDENT_OFFSET="${ORIGINAL_GT_INDENT_OFFSET}"
}

# Test functions with different nesting levels
foo3() {
  echo.log "foo3"
}

foo2() {
  echo.log "foo2"
  foo3
}

foo1() {
  echo.log "foo1"
  foo2
}

# Test 1: Verify echo.log writes to STDERR only (not STDOUT)
test__echo_log__should_write_to_stderr_only() {
  setUp

  # Capture both streams separately
  echo.log "test message" 1>"$STDOUT_FILE" 2>"$STDERR_FILE"

  local stdout_content=$(cat "$STDOUT_FILE")
  local stderr_content=$(cat "$STDERR_FILE")

  # Assert STDOUT is empty
  if [[ -n "$stdout_content" ]]; then
    echo "FAIL: echo.log should not write to STDOUT"
    echo "Expected empty STDOUT"
    echo "Got: '$stdout_content'"
    tearDown
    return 1
  fi

  # Assert STDERR contains the message (strip ANSI codes for comparison)
  local clean_stderr=$(echo "$stderr_content" | sed 's/\x1b\[[0-9;]*m//g')
  if [[ "$clean_stderr" != *"test message"* ]]; then
    echo "FAIL: echo.log did not write to STDERR"
    echo "Expected: 'test message' in STDERR"
    echo "Got: '$clean_stderr'"
    tearDown
    return 1
  fi

  echo "PASS: echo.log writes to STDERR only"
  tearDown
  return 0
}

# Test 2: Verify indentation increases with nesting depth
test__echo_log__should_have_spaces_per_function() {
  setUp

  # Capture STDERR output from nested function calls
  foo1 2>"$STDERR_FILE" 1>/dev/null

  # Strip ANSI color codes from output
  local output=$(cat "$STDERR_FILE" | sed 's/\x1b\[[0-9;]*m//g')

  # Split output into lines
  IFS=$'\n' read -d '' -r -a lines <<< "$output"

  # Check that we have the expected lines
  if [[ ${#lines[@]} -lt 3 ]]; then
    echo "FAIL: Expected at least 3 lines of output, got ${#lines[@]}"
    echo "Output:"
    echo "$output"
    tearDown
    return 1
  fi

  # Find lines containing foo1, foo2, and foo3
  local foo1_line=""
  local foo2_line=""
  local foo3_line=""

  for line in "${lines[@]}"; do
    if [[ "$line" == *"foo1"* ]]; then
      foo1_line="$line"
    elif [[ "$line" == *"foo2"* ]]; then
      foo2_line="$line"
    elif [[ "$line" == *"foo3"* ]]; then
      foo3_line="$line"
    fi
  done

  # Count leading spaces
  local foo1_spaces=0
  local foo2_spaces=0
  local foo3_spaces=0

  # Count spaces at the beginning of each line
  if [[ -n "$foo1_line" ]]; then
    foo1_spaces=$(expr "$foo1_line" : '^ *')
  fi
  if [[ -n "$foo2_line" ]]; then
    foo2_spaces=$(expr "$foo2_line" : '^ *')
  fi
  if [[ -n "$foo3_line" ]]; then
    foo3_spaces=$(expr "$foo3_line" : '^ *')
  fi

  # Verify increasing indentation
  if [[ $foo2_spaces -le $foo1_spaces ]]; then
    echo "FAIL: foo2 should have more spaces than foo1"
    echo "foo1 line: '$foo1_line'"
    echo "foo2 line: '$foo2_line'"
    echo "foo1 spaces: $foo1_spaces"
    echo "foo2 spaces: $foo2_spaces"
    tearDown
    return 1
  fi

  if [[ $foo3_spaces -le $foo2_spaces ]]; then
    echo "FAIL: foo3 should have more spaces than foo2"
    echo "foo2 line: '$foo2_line'"
    echo "foo3 line: '$foo3_line'"
    echo "foo2 spaces: $foo2_spaces"
    echo "foo3 spaces: $foo3_spaces"
    tearDown
    return 1
  fi

  echo "PASS: More embedded functions have more spaces"
  tearDown
  return 0
}

# Test 3: Verify exact spacing pattern (one space per level based on implementation)
test__echo_log__should_add_consistent_spaces_per_level() {
  setUp

  # Capture STDERR output
  foo1 2>"$STDERR_FILE" 1>/dev/null

  # Strip ANSI color codes
  local output=$(cat "$STDERR_FILE" | sed 's/\x1b\[[0-9;]*m//g')

  # Find lines containing foo1, foo2, and foo3
  local foo1_line=$(echo "$output" | grep "foo1")
  local foo2_line=$(echo "$output" | grep "foo2")
  local foo3_line=$(echo "$output" | grep "foo3")

  # Count spaces for each line using expr to count leading spaces
  local foo1_spaces=$(expr "$foo1_line" : '^ *')
  local foo2_spaces=$(expr "$foo2_line" : '^ *')
  local foo3_spaces=$(expr "$foo3_line" : '^ *')

  # Calculate the spacing increments
  local increment1=$((foo2_spaces - foo1_spaces))
  local increment2=$((foo3_spaces - foo2_spaces))

  # Check for consistent spacing increase (should be 1 space per level based on the implementation)
  if [[ $increment1 -ne $increment2 ]]; then
    echo "FAIL: Inconsistent spacing between levels"
    echo "Increment from foo1 to foo2: $increment1 spaces"
    echo "Increment from foo2 to foo3: $increment2 spaces"
    echo "foo1 spaces: $foo1_spaces"
    echo "foo2 spaces: $foo2_spaces"
    echo "foo3 spaces: $foo3_spaces"
    tearDown
    return 1
  fi

  if [[ $increment1 -le 0 ]]; then
    echo "FAIL: Spacing increment should be positive"
    echo "Got increment: $increment1"
    tearDown
    return 1
  fi

  # Based on implementation, it should be 1 space per depth level
  if [[ $increment1 -ne 1 ]]; then
    echo "WARNING: Expected 1 space per level, got $increment1"
  fi

  echo "PASS: Consistent spacing increment per nesting level ($increment1 space(s))"
  tearDown
  return 0
}

# Test 4: Verify STDOUT remains empty when using echo.log
test__echo_log__should_not_output_to_stdout() {
  setUp

  # Run nested functions and capture STDOUT
  foo1 1>"$STDOUT_FILE" 2>/dev/null

  local stdout_content=$(cat "$STDOUT_FILE")

  # STDOUT should be empty
  if [[ -n "$stdout_content" ]]; then
    echo "FAIL: echo.log should not produce any STDOUT"
    echo "STDOUT content: '$stdout_content'"
    tearDown
    return 1
  fi

  echo "PASS: STDOUT remains empty when using echo.log"
  tearDown
  return 0
}

# Test 5: Verify actual output format in STDERR
test__echo_log__stderr_output_format() {
  setUp

  # Capture STDERR
  foo1 2>"$STDERR_FILE" 1>/dev/null

  local stderr_content=$(cat "$STDERR_FILE")

  # Strip ANSI codes for checking
  local clean_content=$(echo "$stderr_content" | sed 's/\x1b\[[0-9;]*m//g')

  # Check that we got output
  if [[ -z "$clean_content" ]]; then
    echo "FAIL: No output captured in STDERR"
    tearDown
    return 1
  fi

  # Verify all expected messages are present
  if [[ "$clean_content" != *"foo1"* ]]; then
    echo "FAIL: 'foo1' not found in STDERR"
    echo "STDERR content: '$clean_content'"
    tearDown
    return 1
  fi

  if [[ "$clean_content" != *"foo2"* ]]; then
    echo "FAIL: 'foo2' not found in STDERR"
    echo "STDERR content: '$clean_content'"
    tearDown
    return 1
  fi

  if [[ "$clean_content" != *"foo3"* ]]; then
    echo "FAIL: 'foo3' not found in STDERR"
    echo "STDERR content: '$clean_content'"
    tearDown
    return 1
  fi

  echo "PASS: All expected messages present in STDERR"
  tearDown
  return 0
}

# Run all tests
run_tests() {
  local total_tests=0
  local passed_tests=0
  local failed_tests=0
  
  echo "Running echo.log test suite..."
  echo "=============================="
  
  for test_func in $(declare -F | grep "^declare -f test__" | awk '{print $3}'); do
    total_tests=$((total_tests + 1))
    echo ""
    echo "Running: $test_func"
    if $test_func; then
      passed_tests=$((passed_tests + 1))
    else
      failed_tests=$((failed_tests + 1))
    fi
  done
  
  echo ""
  echo "=============================="
  echo "Test Results:"
  echo "Total:  $total_tests"
  echo "Passed: $passed_tests"
  echo "Failed: $failed_tests"
  echo "=============================="
  
  if [[ $failed_tests -eq 0 ]]; then
    echo "All tests passed!"
    return 0
  else
    echo "Some tests failed!"
    return 1
  fi
}

# Run tests if script is executed directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
  run_tests
  exit $?
fi