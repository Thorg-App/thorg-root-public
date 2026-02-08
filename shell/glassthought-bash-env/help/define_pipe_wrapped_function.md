This function takes a simple **shell function** and CREATES a wrapper function around it. The wrapper function becomes pipe friendly. 

The use case for this generator is to be able to easily write pipe friendly functions in shell 

### Arguments
- arg1: wrapper function name (this is the function that will be defined).
- arg2: wrapped function name (this is the function that will be called by the wrapper function).

### Example use cases of how this looks in practice:
```bash
_cat(){
  cat "${@:?what to cat}"
}

define_pipe_wrapped_function catm _cat
```

When above is sourced `catm` function is created, and you can use it in pipes like this:
```bash
some_file_names | catm
```

#### Notice _cat wrapper function
Pay attention that this define can only work with **shell functions** and not with externally defined programs like `cat`

```bash
mac> which cat
/bin/cat
```

Hence, for the following to work we need to wrap the `cat` command in a shell function and then pass it to the piped wrapper.

### Q/A
- Why only shell functions can be wrapped with this? 
  - This is done for `define_pipe_wrapped_function` to be able to auto export your wrapped function by running `export -f <wrapped_function_name>`. This is done to make sure that the wrapped function is available in the subshells (in cases you forget to write `export -f <wrapped_function_name>` yourself). But `export -f` is not possible with external programs like `cat` as they are not shell functions. 


## More examples of usage in test format:

```bash
__func_for_define_test_1(){
  echo "[arg1: $1, arg2: $2]"
}
export -f __func_for_define_test_1
define_pipe_wrapped_function _func_for_define_test_1 __func_for_define_test_1

test__define_pipe_wrapped_function_WHEN_no_extra_args(){
  assert_equals "$(echo "hi1" | _func_for_define_test_1)" "[arg1: hi1, arg2: ]"
}

test__define_pipe_wrapped_function_WHEN_there_are_extra_args(){
  assert_equals "$(echo "hi1" | _func_for_define_test_1 "hi2")" "[arg1: hi1, arg2: hi2]"
}
```
