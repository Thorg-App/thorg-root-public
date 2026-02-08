# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Test basic functionality - sets a variable to current time in milliseconds
test__put__now_millis__basic_functionality() {
  local time_ms

  put__now_millis time_ms

  # Check that time_ms is set and is a number
  assert_matches "^[0-9]+$" "${time_ms}"
}

# Test that it works when variable already has a value
test__put__now_millis__overwrite_existing_value() {
  local existing_var="some_old_value"

  put__now_millis existing_var

  # Should no longer be the old value
  assert_not_equals "some_old_value" "${existing_var}"
  assert_matches "^[0-9]+$" "${existing_var}"
}

# Test measuring elapsed time (practical use case)
test__put__now_millis__measure_elapsed_time() {
  local start_time end_time elapsed_ms

  put__now_millis start_time
  sleep 0.01  # Sleep for 10ms
  put__now_millis end_time

  elapsed_ms=$((end_time - start_time))

  # Should have taken at least 5ms (allowing for some variance)
  # Using a simple check instead of complex assertions
  if [[ ${elapsed_ms} -lt 5 ]]; then
    fail "Elapsed time ${elapsed_ms}ms is too short (expected >= 5ms)"
  fi
}

# Test that nameref works correctly (doesn't echo/print the value)
test__put__now_millis__no_stdout_output() {
  local captured_output time_var

  # Capture any stdout output
  captured_output=$(put__now_millis time_var 2>/dev/null)

  # Should not produce any stdout
  assert_equals "" "${captured_output}"
}