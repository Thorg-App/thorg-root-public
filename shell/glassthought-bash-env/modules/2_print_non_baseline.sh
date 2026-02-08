
# This is the offset per level of function that we are in when we use echo.log
#
# Note while it's tempting to set this value to more than one deeper functions
# will more likely to start wrapping if this value is set to more than 1.
#
# Also there is some alignment challenges with 'echo.foo' if this value is more than 1.
export GT_INDENT_OFFSET=1

# Returns the spaces according to function depth, allowing for easier to
# understand echo statements as they are indented according to function depth.
#
# This function is INLINED, look for its name gt__print_spaces_for_function_depth
# references. Inline to avoid $() subshell overhead.
gt__print_spaces_for_function_depth(){
  local spaces=""
  put__indent_spaces_for_function_depth spaces
  echo "${spaces}"
}
export -f gt__print_spaces_for_function_depth

# Sets the number of spaces based on function depth into a variable that you passed in.
#
# ### How to call [Name Reference Functions](http://www.glassthought.com/notes/stvjhf6wransy3il2qpbibv)
#  local spaces
#  put__indent_spaces_for_function_depth spaces
#  # use 'spaces' in your function
put__indent_spaces_for_function_depth(){
  local -n _out_spaces="${1:?name of external variable}"

  _out_spaces=""
  local depth=${#FUNCNAME[@]}
  local how_many_spaces=$((depth - ${GT_INDENT_OFFSET:?}))
  local i
  for ((i=0; i<how_many_spaces; i++)); do
    _out_spaces+=" "
  done
}
export -f put__indent_spaces_for_function_depth

echo.log.disable(){
  export ECHO_LOG__DISABLE="${TRUE:?}"
}

echo.log.enable(){
  export ECHO_LOG__DISABLE="${FALSE:?}"
}

# For now prints something to stderr in DIM color, adding spaces as prefix
# for function depth, to have easier to read indentation.
#
# In the future further configuration could be added.
echo.log(){
  _echo_log_impl "${style_dim:?}${@}"
}
export -f echo.log

echo_log() {
  _echo_log_impl "${style_dim:?}${@}"
}
export -f echo_log


_echo_log_impl(){
  # For when we want to disable logging to console.
  if [[ "${ECHO_LOG__DISABLE:-}" == "${TRUE:?}" ]]; then
    return 0
  fi

  # --------------------------------------------------------------------------------
  # INLINED: gt__print_spaces_for_function_depth
  local depth=${#FUNCNAME[@]}
  local how_many_spaces=$((depth - ${GT_INDENT_OFFSET:?}))
  local spaces=""
  local i
  for ((i=0; i<how_many_spaces; i++)); do
    spaces+=" "
  done

  # --------------------------------------------------------------------------------
  # Actual default implementation starts:
  local formatted_message
  if [[ "${VERBOSE:-}" == "${TRUE:?}" ]]; then
    formatted_message="[$$/$BASHPID][$(date_now_iso8601)]${spaces:?}[${FUNCNAME[2]}] ${*}"
  else
    formatted_message="${spaces:?}${*}"
  fi

  __echo_log__output "${formatted_message:?}"
}
export -f _echo_log_impl

# Prints to stderr in DIM color the function name and its arguments,
# adding spaces for function depth, to have easier to read indentation.
echo.func(){
  # For when we want to disable logging to console.
  if [[ "${ECHO_LOG__DISABLE:-}" == "${TRUE:?}" ]]; then
    return 0
  fi
  # INLINED: gt__print_spaces_for_function_depth
  local depth=${#FUNCNAME[@]}
  local how_many_spaces=$((depth - ${GT_INDENT_OFFSET:?}))
  local spaces=""
  local i
  for ((i=0; i<how_many_spaces; i++)); do
    spaces+=" "
  done

  # Format arguments with quotes
  local quoted_args=""
  local arg
  for arg in "$@"; do
    quoted_args+="'${arg}' "
  done
  # Remove trailing space, since we added one after each argument.
  quoted_args="${quoted_args% }"

  local formatted_message
  if [[ "${VERBOSE:-}" == "${TRUE:?}" ]]; then
    formatted_message="[$$/$BASHPID]${spaces}${FUNCNAME[1]} ${quoted_args}"
  else
    formatted_message="${spaces}${FUNCNAME[1]} ${quoted_args}"
  fi
  __echo_log__output "${style_dim:?}${formatted_message:?}"
}
export -f echo.func

__echo_log__output(){
  local formatted_message="${*}"

  if [[ "${GT__ECHO_LOG__SHOULD_LOG_TO_FILE}" == "${TRUE:?}" ]]; then
    _echo_log__file_record "${formatted_message:?}${_FORMAT_RESET:?}"
  fi

  # When we are under claude code we should minimize what we log, so that it can
  # focus on core output rather than logging output that is helpful to us
  if ! is_under_claude_code; then
    echo -e "${formatted_message:?}${_FORMAT_RESET:?}" >&2
  fi
}
export -f __echo_log__output


_echo_log__file_record(){
  local message="${1:?message}"

  echo "${message:?}" >> "${GT__ECHO_LOG_FILE:?}"
  echo "${message:?}" >> "${GT__ECHO_LOG_FILE_CROSS_PID:?}"
}
export -f _echo_log__file_record

echo_log.env.turn_on_enable_file_logging(){
  export GT__ECHO_LOG__SHOULD_LOG_TO_FILE="${TRUE:?}"
}
export -f echo_log.env.turn_on_enable_file_logging

echo_log.env.turn_off_disable_file_logging(){
  export GT__ECHO_LOG__SHOULD_LOG_TO_FILE="${FALSE:?}"
}
export -f echo_log.env.turn_off_disable_file_logging

echo_log.file.tail(){
  tail -F "${GT__ECHO_LOG_FILE_CROSS_PID:?}"
}
export -f echo_log.file.tail

echo_log.file.cat(){
  cat "${GT__ECHO_LOG_FILE:?}"
}
export -f echo_log.file.cat

# Like echo.log but in yellow color.
echo.log.yellow(){
  _echo_log_impl "${color_yellow:?}${*}"
}
export -f echo.log.yellow

echo.log.red(){
  _echo_log_impl "${color_red:?}${*}"
}
export -f echo.log.red
