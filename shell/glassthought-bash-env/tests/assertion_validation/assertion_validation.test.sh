#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test__assert_equals__exists(){
  type assert_equals &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_not_equals__exists(){
  type assert_not_equals &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_matches__exists(){
  type assert_matches &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_not_matches__exists(){
  type assert_not_matches &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_fail__exists(){
  type assert_fail &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_fails__exists(){
  type assert_fails &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_status_code__exists(){
  type assert_status_code &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_within_delta__exists(){
  type assert_within_delta &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__assert_no_diff__exists(){
  type assert_no_diff &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__fail__exists(){
  type fail &>/dev/null
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}