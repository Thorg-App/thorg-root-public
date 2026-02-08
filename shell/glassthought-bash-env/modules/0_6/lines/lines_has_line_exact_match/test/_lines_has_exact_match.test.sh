#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}


test__lines_has_line_exact_match__found_single_line(){
  local lines="hello world"
  local search_line="hello world"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__lines_has_line_exact_match__found_in_multiple_lines(){
  local lines="$(printf "line1\nline2\nline3")"
  local search_line="line2"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__lines_has_line_exact_match__not_found(){
  local lines="$(printf "line1\nline2\nline3")"
  local search_line="line4"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__lines_has_line_exact_match__empty_lines(){
  local lines=""
  local search_line="something"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__lines_has_line_exact_match__exact_match_not_partial(){
  local lines="$(printf "hello world\nhello\nworld")"
  local search_line="hello"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__lines_has_line_exact_match__partial_not_matched(){
  local lines="$(printf "hello world\nfoo bar")"
  local search_line="hello"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__lines_has_line_exact_match__whitespace_preserved(){
  local lines="$(printf "  spaces before\nno spaces")"
  local search_line="  spaces before"

  _lines.has_exact_match "${lines}" "${search_line}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}
