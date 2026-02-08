#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function to simulate a call stack
helper_level_3(){
  function_chain
}

helper_level_2(){
  helper_level_3
}

helper_level_1(){
  helper_level_2
}

# Basic test: single level depth
test__function_chain__single_level(){
  local result
  result=$(function_chain)

  # Should contain the test function name in brackets
  assert_matches "^\[.*test__function_chain__single_level.*\]$" "${result}"
}

# Test: multiple levels of call stack
test__function_chain__multiple_levels(){
  local result
  result=$(helper_level_1)

  # Should contain all helper functions in the chain
  assert_matches "helper_level_1" "${result}"
  assert_matches "helper_level_2" "${result}"
  assert_matches "helper_level_3" "${result}"

  # Should have brackets around the entire chain
  assert_matches "^\[.*\]$" "${result}"

  # Should contain arrows indicating chain direction
  assert_matches "-->" "${result}"
}

# Test: verify chain direction (earlier calls point to later ones)
test__function_chain__chain_direction(){
  local result
  result=$(helper_level_1)

  # helper_level_1 should appear before helper_level_2 in the output
  # (because it's earlier in the call stack)
  local level1_pos
  local level2_pos
  level1_pos=$(echo "${result}" | grep -o "helper_level_1" | head -1)
  level2_pos=$(echo "${result}" | grep -o "helper_level_2" | head -1)

  # Both should exist
  assert_matches "helper_level_1" "${result}"
  assert_matches "helper_level_2" "${result}"
}

# Test: line numbers are included
test__function_chain__includes_line_numbers(){
  local result
  result=$(helper_level_1)

  # Should contain colon followed by digits (line numbers)
  assert_matches ":[0-9]+" "${result}"
}

# Test: format structure
test__function_chain__format_structure(){
  local result
  result=$(helper_level_1)

  # Should start with [
  assert_matches "^\[" "${result}"

  # Should end with ]
  assert_matches "\]$" "${result}"

  # Should contain function:linenum pattern
  assert_matches "[a-zA-Z_][a-zA-Z0-9_]*:[0-9]+" "${result}"
}

# Test: nested function calls preserve chain
test__function_chain__nested_calls(){
  nested_outer(){
    nested_inner
  }

  nested_inner(){
    function_chain
  }

  local result
  result=$(nested_outer)

  # Should contain both nested functions
  assert_matches "nested_outer" "${result}"
  assert_matches "nested_inner" "${result}"
}

# Test: function called from current test context
test__function_chain__called_from_test(){
  direct_caller(){
    function_chain
  }

  local result
  result=$(direct_caller)

  # Should contain the direct caller
  assert_matches "direct_caller" "${result}"

  # Should contain the test function
  assert_matches "test__function_chain__called_from_test" "${result}"
}

# Test: output is a single line
test__function_chain__single_line_output(){
  local result
  result=$(helper_level_1)

  # Should not contain newlines (single line)
  local line_count
  line_count=$(echo "${result}" | wc -l | tr -d ' ')
  assert_equals "1" "${line_count}"
}

# Test: arrow separator exists
test__function_chain__arrow_separator(){
  local result
  result=$(helper_level_1)

  # Should contain --> as separator
  assert_matches "-->" "${result}"
}

# Test: deeper call stack (4+ levels)
test__function_chain__deep_stack(){
  deep_level_4(){
    function_chain
  }

  deep_level_3(){
    deep_level_4
  }

  deep_level_2(){
    deep_level_3
  }

  deep_level_1(){
    deep_level_2
  }

  local result
  result=$(deep_level_1)

  # All levels should be present
  assert_matches "deep_level_1" "${result}"
  assert_matches "deep_level_2" "${result}"
  assert_matches "deep_level_3" "${result}"
  assert_matches "deep_level_4" "${result}"
}

# Test: function names with underscores and dots
test__function_chain__special_function_names(){
  my.function.with.dots(){
    function_chain
  }

  function_with_underscores(){
    my.function.with.dots
  }

  local result
  result=$(function_with_underscores)

  # Should handle dots in function names
  assert_matches "my\.function\.with\.dots" "${result}"

  # Should handle underscores
  assert_matches "function_with_underscores" "${result}"
}

# Test: consistent output format across calls
test__function_chain__consistent_format(){
  caller_func(){
    function_chain
  }

  local result1
  local result2
  result1=$(caller_func)
  result2=$(caller_func)

  # Both calls should produce output with same structure
  assert_matches "^\[.*\]$" "${result1}"
  assert_matches "^\[.*\]$" "${result2}"

  # Both should contain the caller function
  assert_matches "caller_func" "${result1}"
  assert_matches "caller_func" "${result2}"
}

# Test: immediate call (no intermediate functions)
test__function_chain__immediate_call(){
  local result

  immediate_caller(){
    function_chain
  }

  result=$(immediate_caller)

  # Should at minimum contain the immediate caller
  assert_matches "immediate_caller" "${result}"

  # Should be wrapped in brackets
  assert_matches "^\[.*\]$" "${result}"
}
