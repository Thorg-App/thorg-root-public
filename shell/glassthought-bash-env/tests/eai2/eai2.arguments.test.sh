#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

__test_func_for_eai2__prints_first_3_args_position(){
  echo "arg1=[${1}],arg2=[${2}],arg3=[${3}]"
}

test__eai2_argument_basic(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position 1 2 3 2>/dev/null)"

  assert_equals "arg1=[1],arg2=[2],arg3=[3]" "${result}"
}

test__eai2_argument_string(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position str1 str2 str3 2>/dev/null)"

  assert_equals "arg1=[str1],arg2=[str2],arg3=[str3]" "${result}"
}

test__eai2_argument_string_with_spaces(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position "str 1" "str 2" "str 3" 2>/dev/null)"

  assert_equals "arg1=[str 1],arg2=[str 2],arg3=[str 3]" "${result}"
}

__test_func_for_eai2__explicit_arg_check(){
  if [[ "${1}" != "str 1 a" ]]; then
    echo "FAIL: arg1 expected 'str 1 a' but got '${1}'"
    return 1
  fi
  if [[ "${2}" != "string 2 b" ]]; then
    echo "FAIL: arg2 expected 'string 2 b' but got '${2}'"
    return 1
  fi
  echo "PASS: Arguments correctly preserved"
}

test__eai2_argument_with_tabs(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position $'str\t1' $'str\t2' $'str\t3' 2>/dev/null)"

  assert_equals $'arg1=[str\t1],arg2=[str\t2],arg3=[str\t3]' "${result}"
}

test__eai2_explicit_argument_check(){
  local result
  result="$(eai2 __test_func_for_eai2__explicit_arg_check "str 1 a" "string 2 b" 2>/dev/null)"

  assert_equals "PASS: Arguments correctly preserved" "${result}"
}

test__eai2_argument_with_mixed_spaces_and_tabs(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position $'str \t 1' $'str\t 2' $'str \t3' 2>/dev/null)"

  assert_equals $'arg1=[str \t 1],arg2=[str\t 2],arg3=[str \t3]' "${result}"
}

test__eai2_argument_with_newlines(){
  local result
  result="$(eai2 __test_func_for_eai2__prints_first_3_args_position $'str\n1' $'str\n2' $'str\n3' 2>/dev/null)"

  assert_equals $'arg1=[str\n1],arg2=[str\n2],arg3=[str\n3]' "${result}"
}
