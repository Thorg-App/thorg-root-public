#!/usr/bin/env bash

# Function under test 'function_chain'
# Builds a call chain string showing the stack of function calls
# leading to the current function, with file names and line numbers.
#
# Returns: String formatted as "[caller1:line1 (file1)-->caller2:line2 (file2)-->...]"

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test__function_chain__single_level_call(){
  # Test basic function call with one level
  helper_single_level() {
    function_chain
  }

  local result
  result=$(helper_single_level)

  # Should contain the helper function name
  assert_matches "helper_single_level" "${result}"
  # Should be wrapped in brackets
  assert_matches "^\[.*\]$" "${result}"
}

test__function_chain__two_level_call(){
  # Test with two levels of function calls
  helper_level_two() {
    function_chain
  }

  helper_level_one() {
    helper_level_two
  }

  local result
  result=$(helper_level_one)

  # Should contain both function names
  assert_matches "helper_level_one" "${result}"
  assert_matches "helper_level_two" "${result}"
  # Should contain arrow separator
  assert_matches "-->" "${result}"
}

test__function_chain__three_level_call(){
  # Test with three levels of function calls
  helper_level_three() {
    function_chain
  }

  helper_level_two_b() {
    helper_level_three
  }

  helper_level_one_b() {
    helper_level_two_b
  }

  local result
  result=$(helper_level_one_b)

  # Should contain all three function names
  assert_matches "helper_level_one_b" "${result}"
  assert_matches "helper_level_two_b" "${result}"
  assert_matches "helper_level_three" "${result}"
  # Should have correct arrow ordering (outer-->inner)
  assert_matches "helper_level_one_b.*-->.*helper_level_two_b.*-->.*helper_level_three" "${result}"
}

test__function_chain__contains_line_numbers(){
  # Test that line numbers are included
  helper_with_line_check() {
    function_chain
  }

  local result
  result=$(helper_with_line_check)

  # Should contain colon followed by digits (line numbers)
  assert_matches ":[0-9]+" "${result}"
}

test__function_chain__from_script_file(){
  # Test calling from a .sh file includes filename
  local tmpfile="${GT_BASH_ENV:?}/.tmp/test_function_chain_$$.sh"
  mkdir -p "$(dirname "${tmpfile}")"

  cat > "${tmpfile}" << 'SCRIPT_EOF'
#!/usr/bin/env bash
source "${GT_BASH_ENV:?}/glassthought-env.sh"
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test_script_function() {
  function_chain
}

test_script_function
SCRIPT_EOF

  chmod +x "${tmpfile}"
  local result
  result=$(bash "${tmpfile}")

  # Should contain the script filename
  assert_matches "test_function_chain_.*\.sh" "${result}"

  rm -f "${tmpfile}"
}

test__function_chain__format_with_brackets_and_immediate_caller(){
  # Test that output is wrapped in brackets and shows immediate caller
  helper_bracket_test() {
    function_chain
  }

  local result
  result=$(helper_bracket_test)

  # Should be wrapped in square brackets
  assert_matches "^\[.*\]$" "${result}"
  # The immediate caller should be the last item before the closing bracket
  assert_matches "helper_bracket_test.*\]$" "${result}"
}

test__function_chain__deep_call_stack(){
  # Test with a deeper call stack (5+ levels)
  helper_level_5() {
    function_chain
  }

  helper_level_4() {
    helper_level_5
  }

  helper_level_3() {
    helper_level_4
  }

  helper_level_2() {
    helper_level_3
  }

  helper_level_1() {
    helper_level_2
  }

  local result
  result=$(helper_level_1)

  # Should contain all function names
  assert_matches "helper_level_1" "${result}"
  assert_matches "helper_level_2" "${result}"
  assert_matches "helper_level_3" "${result}"
  assert_matches "helper_level_4" "${result}"
  assert_matches "helper_level_5" "${result}"

  # Should have multiple arrows (at least 4 for our 5 helper levels)
  # Note: test framework adds additional levels, so we check for minimum
  local arrow_count
  arrow_count=$(echo "${result}" | grep -o "\-\->" | wc -l)
  [[ ${arrow_count// /} -ge 4 ]] || fail "Expected at least 4 arrows for 5 levels, got ${arrow_count}"
}

test__function_chain__handles_special_function_names(){
  # Test with function names containing dots and underscores (common in this codebase)
  helper.with.dots() {
    function_chain
  }

  helper_with_underscores() {
    function_chain
  }

  local result_dots
  result_dots=$(helper.with.dots)
  # Should contain the dotted function name
  assert_matches "helper\.with\.dots" "${result_dots}"

  local result_underscores
  result_underscores=$(helper_with_underscores)
  # Should contain the underscored function name
  assert_matches "helper_with_underscores" "${result_underscores}"
}

test__function_chain__recursive_function(){
  # Test with recursive function calls
  helper_recursive() {
    local depth="${1:-0}"

    if [[ "${depth}" -eq 3 ]]; then
      function_chain
    else
      helper_recursive $((depth + 1))
    fi
  }

  local result
  result=$(helper_recursive)

  # Should show multiple instances of the recursive function
  local count
  count=$(echo "${result}" | grep -o "helper_recursive" | wc -l)
  # Should have at least 3 instances (depth 0, 1, 2, 3)
  [[ ${count// /} -ge 3 ]] || fail "Expected at least 3 instances of helper_recursive, got ${count}"
}

test__function_chain__preserves_order(){
  # Test that call order is preserved (outermost to innermost)
  outer_function() {
    middle_function
  }

  middle_function() {
    inner_function
  }

  inner_function() {
    function_chain
  }

  local result
  result=$(outer_function)

  # Extract positions of function names
  local outer_pos
  local middle_pos
  local inner_pos

  outer_pos=$(echo "${result}" | grep -bo "outer_function" | head -1 | cut -d: -f1)
  middle_pos=$(echo "${result}" | grep -bo "middle_function" | head -1 | cut -d: -f1)
  inner_pos=$(echo "${result}" | grep -bo "inner_function" | head -1 | cut -d: -f1)

  # Outer should come before middle, middle before inner
  [[ ${outer_pos} -lt ${middle_pos} ]] || fail "outer_function should appear before middle_function"
  [[ ${middle_pos} -lt ${inner_pos} ]] || fail "middle_function should appear before inner_function"
}

test__function_chain__multiple_calls_produce_consistent_output(){
  # Test that function_chain can be called multiple times with consistent format
  helper_multi_call() {
    function_chain
  }

  local result1
  local result2

  result1=$(helper_multi_call)
  result2=$(helper_multi_call)

  # Both should contain the function name
  assert_matches "helper_multi_call" "${result1}"
  assert_matches "helper_multi_call" "${result2}"
  # Both should be valid chains (wrapped in brackets)
  assert_matches "^\[.*\]$" "${result1}"
  assert_matches "^\[.*\]$" "${result2}"
}

test__function_chain__output_is_single_line(){
  # Test that output is a single line (no newlines in the middle)
  helper_single_line() {
    function_chain
  }

  local result
  result=$(helper_single_line)

  local line_count
  line_count=$(echo "${result}" | wc -l)

  assert_equals "1" "${line_count// /}"
}

test__function_chain__contains_parentheses_for_file_info(){
  # Test that file info is wrapped in parentheses when available
  local tmpfile="${GT_BASH_ENV:?}/.tmp/test_fc_parens_$$.sh"
  mkdir -p "$(dirname "${tmpfile}")"

  cat > "${tmpfile}" << 'SCRIPT_EOF'
#!/usr/bin/env bash
source "${GT_BASH_ENV:?}/glassthought-env.sh"
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test_paren_function() {
  function_chain
}

test_paren_function
SCRIPT_EOF

  chmod +x "${tmpfile}"
  local result
  result=$(bash "${tmpfile}")

  # Should contain parentheses around filename
  assert_matches "([^)]+\.sh)" "${result}"

  rm -f "${tmpfile}"
}

test__function_chain__arrow_separator_format(){
  # Test that arrows are in correct format (-->)
  helper_arrow_outer() {
    helper_arrow_inner
  }

  helper_arrow_inner() {
    function_chain
  }

  local result
  result=$(helper_arrow_outer)

  # Should contain exactly "-->" (not "->", not "=>", etc.)
  assert_matches "-->" "${result}"
  # Should not contain other arrow types
  assert_not_matches "==>" "${result}"
  assert_not_matches "->>" "${result}"
}

test__function_chain__basename_only_not_full_path(){
  # Test that only basename is shown for files, not full path
  local tmpfile="${GT_BASH_ENV:?}/.tmp/deeply/nested/path/test_basename_$$.sh"
  mkdir -p "$(dirname "${tmpfile}")"

  cat > "${tmpfile}" << 'SCRIPT_EOF'
#!/usr/bin/env bash
source "${GT_BASH_ENV:?}/glassthought-env.sh"
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test_basename_function() {
  function_chain
}

test_basename_function
SCRIPT_EOF

  chmod +x "${tmpfile}"
  local result
  result=$(bash "${tmpfile}")

  # Should contain basename
  assert_matches "test_basename_.*\.sh" "${result}"
  # Should NOT contain full path
  assert_not_matches "deeply/nested/path" "${result}"

  rm -rf "${GT_BASH_ENV:?}/.tmp/deeply"
}