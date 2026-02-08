#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that sleeps for a short duration
__test_func_for_ei2__sleep_short(){
  sleep 0.01
  echo "done"
}

# Test that ei2 successfully executes commands with timing
test__ei2_executes_with_timing(){
  local result
  result="$(ei2 __test_func_for_ei2__sleep_short)"

  assert_equals "done" "${result}"
}

# Test that ei2 works with instantaneous commands
test__ei2_instantaneous_command(){
  local result
  result="$(ei2 echo "instant")"

  assert_equals "instant" "${result}"
}

# Test that ei2 logs execution time (verify it doesn't crash on timing logic)
test__ei2_timing_logging_doesnt_crash(){
  # This test verifies that the timing and logging logic doesn't cause failures
  local exit_code
  (
    ei2 true 2>/dev/null
  )
  exit_code=$?

  assert_equals "0" "${exit_code}"
}
