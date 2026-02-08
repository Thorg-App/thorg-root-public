# apply: Calls the passed in function on each of the lines from the STDIN.
#
# Like xargs but can be used with bash defined functions.
#
# Call `apply --help` for usage information. (Or see ./help.md)
#
# Any additional arguments passed to apply after the function, will be
# applied to the function call BEFORE the line from input.
#
# Options:
#   --split         Split each input line on whitespace into separate arguments.
#                   Without this flag, the entire line is passed as a single argument.
#
#   --announce      Print each command to stderr before executing.
#                   Useful for debugging or verbose output.
#
#   --no-fast-fail  Continue processing all inputs even if some fail.
#                   By default, apply stops on the first failure.
#                   With this flag, all inputs are processed and failures are
#                   collected, then reported together at the end.
apply(){
#  echo.log "[apply ${*@Q}]"

  # See if `--help` was passed in, if so stop and display help.
  args.if_help_display_and_stop "${@}"

  # Make sure the input is piped in, apply does not make sense
  # if nothing is piped into it.
  throw.if_not_piped

  # Parse any flags and shift them out.
  args.throw.if_unknown_flags "--split --announce --no-fast-fail" "${@}"
  local should_split_args should_announce no_fast_fail shift_count
  args.put__named_flag_value "--split" should_split_args "${@}"
  args.put__named_flag_value "--announce" should_announce "${@}"
  args.put__named_flag_value "--no-fast-fail" no_fast_fail "${@}"
  args.put__named_flags_count shift_count "${@}"
  shift "${shift_count:?}"


  # Shift out the required function argument.
  local func="${1}"
  shift

  # Validate function argument
  if [[ -z "${func:-}" ]]; then
    throw "Function is a required argument that was missing."
  fi
  shell.is_command_defined "${func:?}" || throw "Function [${func:?}] is not defined."

  # Track failed inputs when no_fast_fail is enabled
  local failed_inputs=()

  # Read input line by line
  while IFS= read -r line || [[ -n "$line" ]]; do
    # [Argument Display with ${*@Q} (Not for ReExecution)](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
    #
    # Construct quoted argument string only if arguments exist
    # Format: " 'arg1' 'arg2'" (note leading space) or empty string if no args
    # - ${*:+...} expands to "..." only when $* is non-empty, otherwise empty string
    # - ${*@Q} quotes each positional parameter for safe re-evaluation by the shell
    local args_quoted="${*:+ ${*@Q}}"

    if [[ "${should_announce}" == "${TRUE:?}" ]]; then
      echo "" >&2
      echo.green "> ${func:?}"${args_quoted}" $line" >&2
    fi

    # Build the line arguments array based on whether we should split
    local line_args=()
    if [[ "${should_split_args}" == "${TRUE:?}" ]]; then
      read -ra line_args <<< "$line"
    else
      line_args=("$line")
    fi

    # Apply the function to the line, passing through any additional arguments first.
    #
    # Typical pattern for most command line tools is
    #     command [options] required_arguments
    # Hence, we pass through the options that are given first and then the line args.
    #
    # If no optional arguments are passed the function will execute as just
    #    "${func:?}" "$line"
    # With func getting $line as the first argument
    #
    # Redirect stdin to /dev/null to prevent invoked functions from consuming
    # the pipe input that apply is reading from (allows is_piped_in to return false)
    if ! "${func:?}" "${@}" "${line_args[@]}" </dev/null; then
      if [[ "${no_fast_fail}" == "${TRUE:?}" ]]; then
        failed_inputs+=("$line")
      else
        throw "Failed to run [${func:?} ${*} ${line_args[*]}]"
      fi
    fi
  done

  # If no_fast_fail was enabled and we had failures, throw with all failed inputs
  if [[ "${no_fast_fail}" == "${TRUE:?}" && ${#failed_inputs[@]} -gt 0 ]]; then
    local failed_list
    printf -v failed_list '\n  - %s' "${failed_inputs[@]}"
    throw "Failed to run [${func:?}] on ${#failed_inputs[@]} input(s):${failed_list}"
  fi
}
export -f apply