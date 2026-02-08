# Function to define shell function that is pipe friendly.
#
# The resulting function will get input from pipe as first argument.
#
# arg1: wrapper function name (this is the function that will be defined)
# arg2: wrapped function name (this is the function that will be called by the wrapper function)
define_pipe_wrapped_function() {
  # type $FUNC is the raw implementation of shell.is_command_defined we
  # aren't using 'shell.is_command_defined' to Allow this define_pipe_wrapped_function
  # before we even get to sourcing shell.is_command_defined

  # This is very core (gets sourced first) function and we need to wait for other
  # functions to actually be present in source prior to using them.
  #
  # In this case 'gt.if_help_display_doc_and_stop' is not necessary for core
  # Functionality and is a user based invoke. Hence, we will only invoke it
  # when it has already been defined.
  if type "gt.if_help_display_doc_and_stop" &> /dev/null; then
    gt.if_help_display_doc_and_stop "${1}"
  fi

  local wrapper_function_name="${1:?wrapper function (result)}"
  local wrapped_function_name="${2:?wrapped function (what are we wrapping)}"

  if ! type "${wrapped_function_name:?}" &> /dev/null; then
    echo "Function: '${wrapped_function_name:?}' is not defined. Cannot generate pipe wrapper."
    return 1
  fi

  # Define the wrapper function
  #
  # Note around argument placement ($wrapped_function_name \"\$line\" \"\$@\")
  #  while for off the shelf functions (\"\$@\" \"\$line\") would likely make more
  #  natural sense like "rg --some-option option-val REQUIRED_VAL" for self written
  #  bash functions (that are used with this utility), the argument first and then
  #  line typically makes more sense as those functions typically use positional
  #  arguments for simplicity. With the first argument being crucially important.
  eval "
  $wrapper_function_name() {
    if ! is_piped; then
      $wrapped_function_name \"\$@\" || {
        echo \"Failed to run function=${wrapped_function_name:?} with args: \$@\"
        return 1
      }
    else
      while IFS= read -r line || [[ -n \"\$line\" ]]; do
        $wrapped_function_name \"\$line\" \"\$@\" || {
          echo \"Failed to run ${wrapped_function_name:?} with args: [\$line \$@]\"
          return 1
        }
      done
    fi
  }
  export -f $wrapped_function_name
  export -f $wrapper_function_name
  "
}
export -f define_pipe_wrapped_function


# Similar to define_pipe_wrapped_function, but differs in that it does NOT export
# either the wrapped command or the newly created command. This approach avoids
# consuming environment variables that would otherwise be passed down to sub-shells,
# helping to prevent hitting environment variable limits.
#
# arg1: wrapper function name (this is the function that will be defined)
# arg2: wrapped function name (this is the function that will be called by the wrapper function)
define_pipe_wrapped_function_no_export() {
  local wrapper_function_name="${1:?wrapper function (result)}"
  local wrapped_function_name="${2:?wrapped function (what are we wrapping)}"

  if ! type "${wrapped_function_name:?}" &> /dev/null; then
    echo "Function: '${wrapped_function_name:?}' is not defined. Cannot generate pipe wrapper."
    return 1
  fi

  eval "
  $wrapper_function_name() {
    if ! is_piped; then
      $wrapped_function_name \"\$@\" || {
        echo \"Failed to run function=${wrapped_function_name:?} with args: \$@\"
        return 1
      }
    else
      while IFS= read -r line || [[ -n \"\$line\" ]]; do
        $wrapped_function_name \"\$line\" \"\$@\" || {
          echo \"Failed to run ${wrapped_function_name:?} with args: [\$line \$@]\"
          return 1
        }
      done
    fi
  }
  "
}
# define_pipe_wrapped_function_no_export does NOT export the functions that it wraps/creates
# but we do need to export this function for the sake of unit tests.
export -f define_pipe_wrapped_function_no_export
