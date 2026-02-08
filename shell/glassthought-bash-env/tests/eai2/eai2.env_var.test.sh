#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

foo() {
  _TEST_VAL="HI1"
}

test__eai2_changes_env_variable(){
  export _TEST_VAL=""

  eai2 foo 2>/dev/null

  assert_equals "${_TEST_VAL}" "HI1"
}
