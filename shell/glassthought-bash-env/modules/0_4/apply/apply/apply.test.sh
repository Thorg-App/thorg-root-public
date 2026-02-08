#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that converts to uppercase
helper_uppercase() {
  echo "${1}" | tr '[:lower:]' '[:upper:]'
}
export -f helper_uppercase

# Helper function that prepends a prefix
helper_prepend() {
  local prefix="${1:?}"
  local value="${2:?}"
  echo "${prefix}${value}"
}
export -f helper_prepend

# Helper function that adds two numbers
helper_add() {
  local num1="${1:?}"
  local num2="${2:?}"
  echo $((num1 + num2))
}
export -f helper_add

# Helper function that takes multiple arguments and joins them with a separator
helper_join() {
  local separator="${1:?}"
  shift
  local IFS="${separator}"
  echo "$*"
}
export -f helper_join

# Helper function that sums all its arguments
helper_sum_all() {
  local sum=0
  for num in "${@}"; do
    sum=$((sum + num))
  done
  echo "${sum}"
}
export -f helper_sum_all

# Helper function that formats arguments as CSV
helper_to_csv() {
  local IFS=","
  echo "$*"
}
export -f helper_to_csv

# Helper function that deliberately fails
helper_fail() {
  return 1
}
export -f helper_fail

# Helper function that echoes input as-is (for testing special characters)
helper_echo() {
  echo "${1}"
}
export -f helper_echo

# Helper function that wraps input in brackets (for testing quoting)
helper_bracket() {
  echo "[${1}]"
}
export -f helper_bracket

test__apply__basic_function_call() {
  local result
  result=$(echo "hello" | apply helper_uppercase)

  assert_equals "HELLO" "${result}"
}

test__apply__multiple_lines() {
  local result
  result=$(echo -e "foo\nbar\nbaz" | apply helper_uppercase)

  local expected="FOO
BAR
BAZ"

  assert_equals "${expected}" "${result}"
}

test__apply__with_optional_arguments() {
  local result
  result=$(echo "world" | apply helper_prepend "hello ")

  assert_equals "hello world" "${result}"
}

test__apply__with_multiple_optional_arguments() {
  local result
  result=$(echo "5" | apply helper_add 10)

  assert_equals "15" "${result}"
}

test__apply__empty_input() {
  local result
  result=$(echo "" | apply helper_uppercase)

  assert_equals "" "${result}"
}

test__apply__missing_function_argument() {
  # Apply without function argument should throw
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply 2>/dev/null"
}

test__apply__undefined_function() {
  # Apply with undefined function should fail
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply nonexistent_function 2>/dev/null"
}

test__apply__not_piped() {
  # Apply without piped input should throw
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "apply helper_uppercase 2>/dev/null"
}

test__apply__unknown_flag() {
  # Apply with unknown flag should throw
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply --unknown-flag helper_uppercase 2>/dev/null"
}

test__apply__multiple_unknown_flags() {
  # Apply with multiple unknown flags should throw
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply --bad1 --bad2 helper_uppercase 2>/dev/null"
}

test__apply__unknown_flag_mixed_with_valid() {
  # Apply with unknown flag mixed with valid flags should throw
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply --split --unknown helper_uppercase 2>/dev/null"
}

test__apply__preserves_line_with_no_newline_at_end() {
  # Test that lines without trailing newline are processed
  local result
  result=$(printf "no_newline" | apply helper_uppercase)

  assert_equals "NO_NEWLINE" "${result}"
}

test__apply__multiline_with_empty_lines() {
  local result
  result=$(echo -e "foo\n\nbar" | apply helper_uppercase)

  local expected="FOO

BAR"

  assert_equals "${expected}" "${result}"
}

# Tests for --split functionality

test__apply__split__basic() {
  # Test that --split splits line into separate arguments
  local result
  result=$(echo "one two three" | apply --split helper_to_csv)

  assert_equals "one,two,three" "${result}"
}

test__apply__split__multiple_lines() {
  # Test that --split works with multiple lines
  local result
  result=$(echo -e "a b c\nx y z" | apply --split helper_to_csv)

  local expected="a,b,c
x,y,z"

  assert_equals "${expected}" "${result}"
}

test__apply__split__with_optional_arguments() {
  # Test that --split works with optional arguments before the line
  local result
  result=$(echo "hello world" | apply --split helper_join "-")

  assert_equals "hello-world" "${result}"
}

test__apply__split__sum_numbers() {
  # Test splitting line of numbers and summing them
  local result
  result=$(echo "10 20 30" | apply --split helper_sum_all)

  assert_equals "60" "${result}"
}

test__apply__split__multiple_lines_sum() {
  # Test splitting multiple lines of numbers
  local result
  result=$(echo -e "1 2 3\n10 20" | apply --split helper_sum_all)

  local expected="6
30"

  assert_equals "${expected}" "${result}"
}

test__apply__split__single_word() {
  # Test that --split with a single word still works
  local result
  result=$(echo "hello" | apply --split helper_uppercase)

  assert_equals "HELLO" "${result}"
}

test__apply__split__empty_line() {
  # Test that --split with empty line produces empty output
  local result
  result=$(echo "" | apply --split helper_to_csv)

  assert_equals "" "${result}"
}

test__apply__split__with_tabs_and_spaces() {
  # Test that --split handles mixed whitespace (tabs and spaces)
  local result
  result=$(printf "one\ttwo  three" | apply --split helper_to_csv)

  assert_equals "one,two,three" "${result}"
}

# Helper function to check if stdin is piped
helper_check_stdin_not_piped() {
  local arg="${1:?}"
  # is_piped_in returns 0 if piped, non-zero if not piped
  if is_piped_in; then
    echo "PIPED:${arg}"
  else
    echo "NOT_PIPED:${arg}"
  fi
}
export -f helper_check_stdin_not_piped

test__apply__stdin_redirected_to_dev_null() {
  # Test that functions invoked via apply don't see stdin as piped
  # This verifies the </dev/null redirect is working correctly
  local result
  result=$(echo -e "line1\nline2" | apply helper_check_stdin_not_piped)

  local expected="NOT_PIPED:line1
NOT_PIPED:line2"

  assert_equals "${expected}" "${result}"
}

# Tests for --announce flag

test__apply__announce__basic() {
  # Test that --announce outputs the command to stderr
  local result stderr_output
  stderr_output=$(echo "hello" | apply --announce helper_uppercase 2>&1 >/dev/null)

  # Should contain the function name and the input
  assert_matches "helper_uppercase" "${stderr_output}"
  assert_matches "hello" "${stderr_output}"
}

test__apply__announce__with_arguments() {
  # Test that --announce shows optional arguments
  local stderr_output
  stderr_output=$(echo "world" | apply --announce helper_prepend "hello " 2>&1 >/dev/null)

  # Should show function name, arguments, and input
  assert_matches "helper_prepend" "${stderr_output}"
  assert_matches "'hello '" "${stderr_output}"
  assert_matches "world" "${stderr_output}"
}

test__apply__announce__stdout_not_affected() {
  # Test that --announce doesn't affect stdout output
  local result
  result=$(echo "test" | apply --announce helper_uppercase 2>/dev/null)

  assert_equals "TEST" "${result}"
}

# Tests for --announce with --split combination

test__apply__announce_split__basic() {
  # Test that --announce and --split work together
  local result stderr_output
  stderr_output=$(echo "one two" | apply --announce --split helper_to_csv 2>&1 >/dev/null)
  result=$(echo "one two" | apply --announce --split helper_to_csv 2>/dev/null)

  # Stderr should show the announcement
  assert_matches "helper_to_csv" "${stderr_output}"
  # Stdout should have correct result
  assert_equals "one,two" "${result}"
}

test__apply__split_announce__order_variation() {
  # Test that flag order doesn't matter (--split --announce)
  local result
  result=$(echo "a b c" | apply --split --announce helper_to_csv 2>/dev/null)

  assert_equals "a,b,c" "${result}"
}

# Tests for function failure propagation

test__apply__function_failure__propagates_error() {
  # Test that when a function fails, apply exits with error
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test' | apply helper_fail 2>/dev/null"
}

test__apply__function_failure__with_split() {
  # Test that function failure propagates with --split
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "echo 'test data' | apply --split helper_fail 2>/dev/null"
}

# Tests for special characters and quoting scenarios

test__apply__special_chars__single_quotes() {
  # Test that single quotes in input are preserved
  local result
  result=$(echo "it's working" | apply helper_echo)

  assert_equals "it's working" "${result}"
}

test__apply__special_chars__double_quotes() {
  # Test that double quotes in input are preserved
  local result
  result=$(echo 'say "hello"' | apply helper_echo)

  assert_equals 'say "hello"' "${result}"
}

test__apply__special_chars__dollar_sign() {
  # Test that dollar signs don't get expanded
  local result
  result=$(echo 'cost is $100' | apply helper_echo)

  assert_equals 'cost is $100' "${result}"
}

test__apply__special_chars__backticks() {
  # Test that backticks are preserved (not executed)
  local result
  result=$(echo 'run `command`' | apply helper_echo)

  assert_equals 'run `command`' "${result}"
}

test__apply__special_chars__backslash() {
  # Test that backslashes are preserved
  local result
  result=$(echo 'path\to\file' | apply helper_echo)

  assert_equals 'path\to\file' "${result}"
}

test__apply__special_chars__asterisk() {
  # Test that asterisks don't get expanded
  local result
  result=$(echo 'file*.txt' | apply helper_echo)

  assert_equals 'file*.txt' "${result}"
}

test__apply__special_chars__pipe() {
  # Test that pipe characters are preserved
  local result
  result=$(echo 'cmd1 | cmd2' | apply helper_bracket)

  assert_equals '[cmd1 | cmd2]' "${result}"
}

test__apply__special_chars__semicolon() {
  # Test that semicolons are preserved
  local result
  result=$(echo 'cmd1; cmd2' | apply helper_bracket)

  assert_equals '[cmd1; cmd2]' "${result}"
}

test__apply__special_chars__ampersand() {
  # Test that ampersands are preserved
  local result
  result=$(echo 'run & background' | apply helper_bracket)

  assert_equals '[run & background]' "${result}"
}

test__apply__special_chars__mixed_quotes() {
  # Test mixed single and double quotes
  local result
  result=$(echo "it's a \"test\"" | apply helper_echo)

  assert_equals "it's a \"test\"" "${result}"
}

test__apply__special_chars__parentheses() {
  # Test that parentheses are preserved
  local result
  result=$(echo 'func(arg1, arg2)' | apply helper_echo)

  assert_equals 'func(arg1, arg2)' "${result}"
}

test__apply__special_chars__curly_braces() {
  # Test that curly braces are preserved
  local result
  result=$(echo 'var=${value}' | apply helper_echo)

  assert_equals 'var=${value}' "${result}"
}

test__apply__special_chars__newline_literal() {
  # Test that literal \n string (not actual newline) is preserved
  local result
  result=$(echo 'text\nmore' | apply helper_echo)

  assert_equals 'text\nmore' "${result}"
}

test__apply__special_chars__tab_literal() {
  # Test that literal \t string (not actual tab) is preserved
  local result
  result=$(echo 'col1\tcol2' | apply helper_echo)

  assert_equals 'col1\tcol2' "${result}"
}

test__apply__special_chars__exclamation() {
  # Test that exclamation marks are preserved
  local result
  result=$(echo 'hello!' | apply helper_echo)

  assert_equals 'hello!' "${result}"
}

test__apply__special_chars__hash() {
  # Test that hash/pound signs are preserved
  local result
  result=$(echo '#comment' | apply helper_echo)

  assert_equals '#comment' "${result}"
}

test__apply__special_chars__at_sign() {
  # Test that @ signs are preserved
  local result
  result=$(echo 'user@host' | apply helper_echo)

  assert_equals 'user@host' "${result}"
}

test__apply__special_chars__percent() {
  # Test that percent signs are preserved
  local result
  result=$(echo '100% complete' | apply helper_echo)

  assert_equals '100% complete' "${result}"
}

test__apply__special_chars__complex_bash_expression() {
  # Test complex expression with multiple special characters
  local result
  result=$(echo 'if [ "$var" == "value" ]; then echo "yes"; fi' | apply helper_bracket)

  assert_equals '[if [ "$var" == "value" ]; then echo "yes"; fi]' "${result}"
}

test__apply__split__special_chars_in_words() {
  # Test --split with special characters within words
  local result
  result=$(echo "it's \"quoted\" test" | apply --split helper_to_csv)

  assert_equals "it's,\"quoted\",test" "${result}"
}


# Helper function that fails on specific input
helper_fail_on() {
  local fail_value="${1:?}"
  local input="${2:?}"
  if [[ "${input}" == "${fail_value}" ]]; then
    return 1
  fi
  echo "${input}"
}
export -f helper_fail_on

# Helper function that tracks calls and fails on specific input
# Uses a temp file to track what was processed
helper_track_and_fail_on() {
  local fail_value="${1:?}"
  local track_file="${2:?}"
  local input="${3:?}"
  echo "${input}" >> "${track_file}"
  if [[ "${input}" == "${fail_value}" ]]; then
    return 1
  fi
  echo "${input}"
}
export -f helper_track_and_fail_on

# Tests for default fast-fail behavior

test__apply__fast_fail__stops_on_first_failure() {
  # Test that by default, apply stops processing after first failure
  local track_file
  track_file=$(mktemp)

  # Input: a, b, FAIL, c, d - should stop at FAIL and not process c, d
  echo -e "a\nb\nFAIL\nc\nd" | apply helper_track_and_fail_on "FAIL" "${track_file}" 2>/dev/null || true

  local processed
  processed=$(cat "${track_file}")
  rm -f "${track_file}"

  local expected="a
b
FAIL"

  assert_equals "${expected}" "${processed}"
}

test__apply__fast_fail__exits_with_error() {
  # Test that fast-fail exits with error status
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" \
    "echo -e 'a\nFAIL\nb' | apply helper_fail_on 'FAIL' 2>/dev/null"
}

test__apply__fast_fail__first_item_failure() {
  # Test fast-fail when first item fails
  local track_file
  track_file=$(mktemp)

  echo -e "FAIL\na\nb" | apply helper_track_and_fail_on "FAIL" "${track_file}" 2>/dev/null || true

  local processed
  processed=$(cat "${track_file}")
  rm -f "${track_file}"

  # Should only have processed FAIL before stopping
  assert_equals "FAIL" "${processed}"
}

# Tests for --no-fast-fail behavior

test__apply__no_fast_fail__processes_all_inputs() {
  # Test that --no-fast-fail processes all inputs even after failures
  local track_file
  track_file=$(mktemp)

  echo -e "a\nb\nFAIL\nc\nd" | apply --no-fast-fail helper_track_and_fail_on "FAIL" "${track_file}" 2>/dev/null || true

  local processed
  processed=$(cat "${track_file}")
  rm -f "${track_file}"

  local expected="a
b
FAIL
c
d"

  assert_equals "${expected}" "${processed}"
}

test__apply__no_fast_fail__collects_multiple_failures() {
  # Test that --no-fast-fail collects all failures
  local track_file
  track_file=$(mktemp)

  # Helper that fails on any line containing "FAIL"
  helper_fail_on_pattern() {
    local track_file="${1:?}"
    local input="${2:?}"
    echo "${input}" >> "${track_file}"
    if [[ "${input}" == *"FAIL"* ]]; then
      return 1
    fi
    echo "${input}"
  }
  export -f helper_fail_on_pattern

  echo -e "ok1\nFAIL1\nok2\nFAIL2\nok3" | apply --no-fast-fail helper_fail_on_pattern "${track_file}" 2>/dev/null || true

  local processed
  processed=$(cat "${track_file}")
  rm -f "${track_file}"

  local expected="ok1
FAIL1
ok2
FAIL2
ok3"

  assert_equals "${expected}" "${processed}"
}

test__apply__no_fast_fail__exits_with_error_after_all_processed() {
  # Test that --no-fast-fail still exits with error when there are failures
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" \
    "echo -e 'a\nFAIL\nb' | apply --no-fast-fail helper_fail_on 'FAIL' 2>/dev/null"
}

test__apply__no_fast_fail__error_message_lists_failed_inputs() {
  # Test that error message includes all failed inputs
  local stderr_output
  stderr_output=$(echo -e "ok\nFAIL1\nok2\nFAIL2" | apply --no-fast-fail helper_fail_on "FAIL1" 2>&1 || true)

  # Note: This test assumes FAIL1 is the only match for helper_fail_on "FAIL1"
  # The error message should mention FAIL1
  assert_matches "FAIL1" "${stderr_output}"
}

test__apply__no_fast_fail__success_when_no_failures() {
  # Test that --no-fast-fail succeeds when there are no failures
  local result
  result=$(echo -e "a\nb\nc" | apply --no-fast-fail helper_uppercase)

  local expected="A
B
C"

  assert_equals "${expected}" "${result}"
}

test__apply__no_fast_fail__with_split() {
  # Test that --no-fast-fail works with --split
  local track_file
  track_file=$(mktemp)

  helper_split_track_fail() {
    local track_file="${1:?}"
    shift
    local joined="${*}"
    echo "${joined}" >> "${track_file}"
    if [[ "${joined}" == *"FAIL"* ]]; then
      return 1
    fi
    echo "${joined}"
  }
  export -f helper_split_track_fail

  echo -e "a b c\nFAIL x\nd e f" | apply --no-fast-fail --split helper_split_track_fail "${track_file}" 2>/dev/null || true

  local processed
  processed=$(cat "${track_file}")
  rm -f "${track_file}"

  local expected="a b c
FAIL x
d e f"

  assert_equals "${expected}" "${processed}"
}

test__apply__no_fast_fail__with_announce() {
  # Test that --no-fast-fail works with --announce
  local result
  result=$(echo -e "a\nb\nc" | apply --no-fast-fail --announce helper_uppercase 2>/dev/null)

  local expected="A
B
C"

  assert_equals "${expected}" "${result}"
}

test__apply__no_fast_fail__all_flags_combined() {
  # Test --no-fast-fail with --split and --announce together
  local result
  result=$(echo -e "one two\nthree four" | apply --no-fast-fail --split --announce helper_to_csv 2>/dev/null)

  local expected="one,two
three,four"

  assert_equals "${expected}" "${result}"
}

test__apply__no_fast_fail__single_failure() {
  # Test --no-fast-fail with exactly one failure
  local stderr_output
  stderr_output=$(echo -e "ok1\nFAIL\nok2" | apply --no-fast-fail helper_fail_on "FAIL" 2>&1 || true)

  # Error message should indicate 1 failure
  assert_matches "1 input" "${stderr_output}"
  assert_matches "FAIL" "${stderr_output}"
}

test__apply__no_fast_fail__all_fail() {
  # Test --no-fast-fail when all inputs fail
  local stderr_output
  stderr_output=$(echo -e "FAIL\nFAIL\nFAIL" | apply --no-fast-fail helper_fail_on "FAIL" 2>&1 || true)

  # Error message should indicate 3 failures
  assert_matches "3 input" "${stderr_output}"
}

test__apply__no_fast_fail__empty_input() {
  # Test --no-fast-fail with empty input
  local result
  result=$(echo "" | apply --no-fast-fail helper_uppercase)

  assert_equals "" "${result}"
}

test__apply__no_fast_fail__preserves_successful_output() {
  # Test that successful outputs are still printed even when some fail
  local result
  result=$(echo -e "hello\nFAIL\nworld" | apply --no-fast-fail helper_fail_on "FAIL" 2>/dev/null || true)

  local expected="hello
world"

  assert_equals "${expected}" "${result}"
}