

__func_arg1(){
  echo "arg1=[${1}]"
}
export -f __func_arg1
define_pipe_wrapped_function_no_export foo __func_arg1
export -f foo

__func_multi_args(){
  echo "arg1=[${1}] arg2=[${2}] arg3=[${3}]"
}
export -f __func_multi_args
define_pipe_wrapped_function_no_export _func_multi_args __func_multi_args
export -f _func_multi_args

__func_i_fail(){
  return 1
}
export -f __func_i_fail
define_pipe_wrapped_function_no_export _func_i_fail __func_i_fail
export -f _func_i_fail

__func_nonexistent(){
  echo "this should not be called"
}

test__define_pipe_wrapped_function_no_export__wraps_basic_function(){
  result=$(echo val1 | foo)

  assert_equals "arg1=[val1]" "${result}"
}


test__define_pipe_wrapped_function_no_export__passes_multiple_args_piped(){
  result=$(echo val1 | _func_multi_args arg2 arg3)

  assert_equals "arg1=[val1] arg2=[arg2] arg3=[arg3]" "${result}"
}



test__define_pipe_wrapped_function_no_export__handles_multiple_lines(){
  result=$(printf "line1\nline2\nline3" | foo)
  expected="arg1=[line1]
arg1=[line2]
arg1=[line3]"

  assert_equals "${expected}" "${result}"
}

test__define_pipe_wrapped_function_no_export__handles_empty_pipe(){
  result=$(printf "" | foo)

  assert_equals "" "${result}"
}

test__define_pipe_wrapped_function_no_export__fails_for_nonexistent_function(){
  # Temporarily undefine the function to test error case
  unset -f __func_nonexistent

  result=$(define_pipe_wrapped_function_no_export baz __func_nonexistent 2>&1)

   [[ "${result}" == *"Function: '__func_nonexistent' is not defined"* ]] || fail "Expected error message not found"
}

test__define_pipe_wrapped_function_no_export__exports_functions(){
  # Test that both wrapper and wrapped functions are exported and work in subshells
  wrapped_result=$(bash -c "echo test_export | foo")
  direct_result=$(bash -c "__func_arg1 direct_test")

  assert_equals "arg1=[test_export]" "${wrapped_result}"
  assert_equals "arg1=[direct_test]" "${direct_result}"
}

test__failing_function_gives_arguments(){
  caught=$(echo hi1 | _func_i_fail hi2)

  # First make sure that the error code is set
  assert_equals "$?" 1

  [[ "${caught}" == *"hi1"* ]] || fail "Expected error message=[${caught}] to contain piped in arg [hi1]"
  [[ "${caught}" == *"hi2"* ]] || fail "Expected error message=[${caught}] to contain piped in arg [hi2]"
}

test__define_pipe_wrapped_function_no_export__handles_direct_call(){
  result=$(foo val2)

  assert_equals "arg1=[val2]" "${result}"
}

test__define_pipe_wrapped_function_no_export__passes_multiple_args_direct(){
  result=$(_func_multi_args val1 val2 val3)

  assert_equals "arg1=[val1] arg2=[val2] arg3=[val3]" "${result}"
}