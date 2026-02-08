#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Helper function that prints the first 3 arguments with their positions
__test_func_for_ei2__prints_first_3_args_position(){
  echo "arg1=[${1}],arg2=[${2}],arg3=[${3}]"
}

# Helper function that performs explicit argument validation
__test_func_for_ei2__explicit_arg_check(){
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

# Test basic argument passing with numbers
test__ei2_argument_basic(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position 1 2 3)"

  assert_equals "arg1=[1],arg2=[2],arg3=[3]" "${result}"
}

# Test argument passing with simple strings
test__ei2_argument_string(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position str1 str2 str3)"

  assert_equals "arg1=[str1],arg2=[str2],arg3=[str3]" "${result}"
}

# Test argument passing with strings containing spaces
test__ei2_argument_string_with_spaces(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position "str 1" "str 2" "str 3")"

  assert_equals "arg1=[str 1],arg2=[str 2],arg3=[str 3]" "${result}"
}

# Test argument passing with strings containing tabs
test__ei2_argument_with_tabs(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position $'str\t1' $'str\t2' $'str\t3')"

  assert_equals $'arg1=[str\t1],arg2=[str\t2],arg3=[str\t3]' "${result}"
}

# Test explicit argument check to ensure no corruption
test__ei2_explicit_argument_check(){
  local result
  result="$(ei2 __test_func_for_ei2__explicit_arg_check "str 1 a" "string 2 b")"

  assert_equals "PASS: Arguments correctly preserved" "${result}"
}

# Test argument passing with mixed spaces and tabs
test__ei2_argument_with_mixed_spaces_and_tabs(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position $'str \t 1' $'str\t 2' $'str \t3')"

  assert_equals $'arg1=[str \t 1],arg2=[str\t 2],arg3=[str \t3]' "${result}"
}

# Test argument passing with newlines
test__ei2_argument_with_newlines(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position $'str\n1' $'str\n2' $'str\n3')"

  assert_equals $'arg1=[str\n1],arg2=[str\n2],arg3=[str\n3]' "${result}"
}

# Test passing many arguments
test__ei2_many_arguments(){
  __test_func_for_ei2__prints_all_args(){
    echo "$#"
  }

  local result
  result="$(ei2 __test_func_for_ei2__prints_all_args 1 2 3 4 5 6 7 8 9 10)"

  assert_equals "10" "${result}"
}

# Test passing empty string as argument
test__ei2_empty_string_argument(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position "" "arg2" "")"

  assert_equals "arg1=[],arg2=[arg2],arg3=[]" "${result}"
}

# Test passing special characters in arguments
test__ei2_special_characters(){
  local result
  result="$(ei2 __test_func_for_ei2__prints_first_3_args_position '$VAR' '*' '?')"

  assert_equals 'arg1=[$VAR],arg2=[*],arg3=[?]' "${result}"
}
