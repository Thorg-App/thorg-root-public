#!/usr/bin/env bash

# Test is_true function

test__is_true__returns_0_for_TRUE_variable(){
  result=$(is_true "${TRUE}"; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_true__returns_0_for_string_true(){
  result=$(is_true "true"; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_true__returns_1_for_empty_string(){
  result=$(is_true ""; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

test__is_true__returns_1_for_false(){
  result=$(is_true "false"; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

test__is_true__returns_1_for_random_string(){
  result=$(is_true "random_string"; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

test__is_true__returns_1_for_FALSE_variable(){
  result=$(is_true "${FALSE}"; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

# Test is_not_true function

test__is_not_true__returns_1_for_TRUE_variable(){
  result=$(is_not_true "${TRUE}"; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

test__is_not_true__returns_1_for_string_true(){
  result=$(is_not_true "true"; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}

test__is_not_true__returns_0_for_empty_string(){
  result=$(is_not_true ""; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_not_true__returns_0_for_false(){
  result=$(is_not_true "false"; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_not_true__returns_0_for_random_string(){
  result=$(is_not_true "random_string"; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_not_true__returns_0_for_FALSE_variable(){
  result=$(is_not_true "${FALSE}"; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}
