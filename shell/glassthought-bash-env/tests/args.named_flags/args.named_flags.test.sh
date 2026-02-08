#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# ==============================================================================
# args.has_named_flag tests
# ==============================================================================

test__args_has_named_flag__flag_exists_returns_0(){
  local exit_code
  args.has_named_flag "--verbose" --verbose && exit_code=$? || exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_has_named_flag__flag_not_exists_returns_1(){
  local exit_code
  args.has_named_flag "--verbose" --debug --quiet && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_has_named_flag__flag_exists_among_multiple(){
  local exit_code
  args.has_named_flag "--debug" --verbose --debug --quiet && exit_code=$? || exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_has_named_flag__flag_exists_at_end(){
  local exit_code
  args.has_named_flag "--quiet" --verbose --debug --quiet && exit_code=$? || exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_has_named_flag__stops_at_non_flag_argument(){
  # Should stop searching when it hits a non-flag argument
  local exit_code
  args.has_named_flag "--target" --source some_file --target && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_has_named_flag__no_flags_provided(){
  local exit_code
  args.has_named_flag "--verbose" && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_has_named_flag__empty_arguments(){
  local exit_code
  args.has_named_flag "--verbose" "" && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_has_named_flag__single_dash_not_matched(){
  # Single dash flags should not be matched
  local exit_code
  args.has_named_flag "--verbose" -v --debug && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_has_named_flag__partial_match_not_found(){
  # --verb should not match --verbose
  local exit_code
  args.has_named_flag "--verb" --verbose && exit_code=$? || exit_code=$?
  assert_equals "1" "${exit_code}"
}

# Error cases
test__args_has_named_flag__missing_arg_name(){
  local exit_code
  (args.has_named_flag "" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_has_named_flag__arg_name_without_double_dash(){
  local exit_code
  (args.has_named_flag "verbose" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_has_named_flag__arg_name_with_single_dash(){
  local exit_code
  (args.has_named_flag "-v" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_has_named_flag__no_parameters(){
  local exit_code
  (args.has_named_flag) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# ==============================================================================
# args.put__named_flag_value tests
# ==============================================================================

test__args_put__named_flag_value__flag_exists_sets_true(){
  local result
  args.put__named_flag_value "--verbose" result --verbose --debug
  assert_equals "${TRUE:?}" "${result}"
}

test__args_put__named_flag_value__flag_not_exists_sets_false(){
  local result
  args.put__named_flag_value "--verbose" result --debug --quiet
  assert_equals "${FALSE:?}" "${result}"
}

test__args_put__named_flag_value__flag_exists_among_multiple(){
  local result
  args.put__named_flag_value "--debug" result --verbose --debug --quiet
  assert_equals "${TRUE:?}" "${result}"
}

test__args_put__named_flag_value__multiple_flags_checked_separately(){
  local verbose_flag
  local debug_flag
  local missing_flag

  args.put__named_flag_value "--verbose" verbose_flag --verbose --debug
  args.put__named_flag_value "--debug" debug_flag --verbose --debug
  args.put__named_flag_value "--missing" missing_flag --verbose --debug

  assert_equals "${TRUE:?}" "${verbose_flag}"
  assert_equals "${TRUE:?}" "${debug_flag}"
  assert_equals "${FALSE:?}" "${missing_flag}"
}

test__args_put__named_flag_value__no_flags_provided(){
  local result
  args.put__named_flag_value "--verbose" result
  assert_equals "${FALSE:?}" "${result}"
}

test__args_put__named_flag_value__stops_at_non_flag(){
  local result
  # --target comes after non-flag argument, so should not be found
  args.put__named_flag_value "--target" result --source some_file --target
  assert_equals "${FALSE:?}" "${result}"
}

# Error cases
test__args_put__named_flag_value__missing_flag_name(){
  local result
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.put__named_flag_value "" result --verbose) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_put__named_flag_value__missing_variable_name(){
  local exit_code
  # Parameter expansion ${2:?} exits with code 1, not 3
  (args.put__named_flag_value "--verbose" "" --verbose) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_put__named_flag_value__flag_name_without_double_dash(){
  local result
  local exit_code
  # This uses throw, so should exit with code 3
  (args.put__named_flag_value "verbose" result --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_put__named_flag_value__no_parameters(){
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.put__named_flag_value) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

# ==============================================================================
# args.put__named_flags_count tests
# ==============================================================================

test__args_put__named_flags_count__no_flags(){
  local count
  args.put__named_flags_count count some_file another_file
  assert_equals "0" "${count}"
}

test__args_put__named_flags_count__single_flag(){
  local count
  args.put__named_flags_count count --verbose
  assert_equals "1" "${count}"
}

test__args_put__named_flags_count__multiple_flags(){
  local count
  args.put__named_flags_count count --verbose --debug --quiet
  assert_equals "3" "${count}"
}

test__args_put__named_flags_count__stops_at_non_flag(){
  local count
  # Should count flags before non-flag argument, not after
  args.put__named_flags_count count --verbose --debug some_file --quiet
  assert_equals "2" "${count}"
}

test__args_put__named_flags_count__no_arguments(){
  local count
  args.put__named_flags_count count
  assert_equals "0" "${count}"
}

test__args_put__named_flags_count__single_dash_not_counted(){
  local count
  # Single dash arguments are not flags
  args.put__named_flags_count count -v -d
  assert_equals "0" "${count}"
}

test__args_put__named_flags_count__mixed_single_and_double_dash(){
  local count
  # Function stops at first non-double-dash argument (including single-dash)
  args.put__named_flags_count count --verbose -v --debug -d
  assert_equals "1" "${count}"
}

test__args_put__named_flags_count__flags_only_before_arguments(){
  local count
  args.put__named_flags_count count --flag1 --flag2 arg1 arg2
  assert_equals "2" "${count}"
}

# Error cases
test__args_put__named_flags_count__missing_variable_name(){
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.put__named_flags_count "" --verbose) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_put__named_flags_count__no_parameters(){
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.put__named_flags_count) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

# ==============================================================================
# args.throw.if_unknown_flags tests
# ==============================================================================

test__args_throw_if_unknown_flags__all_flags_allowed(){
  # Should not throw when all flags are allowed
  args.throw.if_unknown_flags "--verbose --debug" --verbose --debug
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_throw_if_unknown_flags__single_allowed_flag(){
  args.throw.if_unknown_flags "--verbose" --verbose
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_throw_if_unknown_flags__no_flags_provided(){
  # Should not throw when no flags are provided
  args.throw.if_unknown_flags "--verbose --debug" some_file
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_throw_if_unknown_flags__subset_of_allowed_flags(){
  # Using only some of the allowed flags should be fine
  args.throw.if_unknown_flags "--verbose --debug --quiet" --verbose --debug
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_throw_if_unknown_flags__stops_at_non_flag(){
  # Should stop checking after non-flag argument
  # Even though --unknown comes after, it shouldn't be checked
  args.throw.if_unknown_flags "--verbose" --verbose some_file --unknown
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__args_throw_if_unknown_flags__partial_match_not_allowed(){
  # --verbose should not match --verb
  local exit_code
  (args.throw.if_unknown_flags "--verb" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Error cases
test__args_throw_if_unknown_flags__unknown_flag_throws(){
  local exit_code
  (args.throw.if_unknown_flags "--verbose --debug" --verbose --unknown) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_throw_if_unknown_flags__single_unknown_flag_throws(){
  local exit_code
  (args.throw.if_unknown_flags "--verbose" --debug) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_throw_if_unknown_flags__allowed_without_double_dash(){
  # Allowed flags must start with --
  local exit_code
  (args.throw.if_unknown_flags "verbose debug" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_throw_if_unknown_flags__allowed_with_single_dash(){
  # Allowed flags must start with --, not -
  local exit_code
  (args.throw.if_unknown_flags "-v -d" --verbose) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__args_throw_if_unknown_flags__missing_allowed_flags_param(){
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.throw.if_unknown_flags "" --verbose) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_throw_if_unknown_flags__no_parameters(){
  local exit_code
  # Parameter expansion ${1:?} exits with code 1, not 3
  (args.throw.if_unknown_flags) || exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__args_throw_if_unknown_flags__multiple_unknown_flags(){
  local exit_code
  (args.throw.if_unknown_flags "--verbose" --debug --quiet) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# ==============================================================================
# Integration tests - typical usage patterns
# ==============================================================================

test__integration__typical_usage_pattern(){
  # Simulate typical usage with multiple flags
  local verbose debug quiet shift_count

  # First validate flags
  args.throw.if_unknown_flags "--verbose --debug --quiet" --verbose --debug file1 file2

  # Get individual flag values
  args.put__named_flag_value "--verbose" verbose --verbose --debug file1 file2
  args.put__named_flag_value "--debug" debug --verbose --debug file1 file2
  args.put__named_flag_value "--quiet" quiet --verbose --debug file1 file2

  # Get shift count
  args.put__named_flags_count shift_count --verbose --debug file1 file2

  # Verify results
  assert_equals "${TRUE:?}" "${verbose}"
  assert_equals "${TRUE:?}" "${debug}"
  assert_equals "${FALSE:?}" "${quiet}"
  assert_equals "2" "${shift_count}"
}

test__integration__no_flags_usage(){
  local verbose shift_count

  # When no flags are provided
  args.throw.if_unknown_flags "--verbose" file1 file2
  args.put__named_flag_value "--verbose" verbose file1 file2
  args.put__named_flags_count shift_count file1 file2

  assert_equals "${FALSE:?}" "${verbose}"
  assert_equals "0" "${shift_count}"
}

test__integration__flags_before_arguments(){
  local flag1 flag2 shift_count

  # Flags must come before regular arguments
  args.throw.if_unknown_flags "--flag1 --flag2" --flag1 --flag2 arg1 arg2
  args.put__named_flag_value "--flag1" flag1 --flag1 --flag2 arg1 arg2
  args.put__named_flag_value "--flag2" flag2 --flag1 --flag2 arg1 arg2
  args.put__named_flags_count shift_count --flag1 --flag2 arg1 arg2

  assert_equals "${TRUE:?}" "${flag1}"
  assert_equals "${TRUE:?}" "${flag2}"
  assert_equals "2" "${shift_count}"
}

test__integration__mixed_case_sensitivity(){
  local result

  # Flags are case-sensitive
  args.put__named_flag_value "--Verbose" result --verbose
  assert_equals "${FALSE:?}" "${result}"

  args.put__named_flag_value "--verbose" result --Verbose
  assert_equals "${FALSE:?}" "${result}"

  args.put__named_flag_value "--VERBOSE" result --verbose
  assert_equals "${FALSE:?}" "${result}"
}
