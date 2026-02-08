# Like eai2 but captures output to temporary files. Separates STDOUT and STDERR.
#
# This is also quite useful to keep the tokens of claude down due to rebuilds.
eai2_capture_out(){
  local cmd="${1:?cmd}"
  shift

  # [Argument Display with ${*@Q} (Not for ReExecution)](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
  #
  # Construct quoted argument string only if arguments exist
  # Format: " 'arg1' 'arg2'" (note leading space) or empty string if no args
  # - ${*:+...} expands to "..." only when $* is non-empty, otherwise empty string
  # - ${*@Q} quotes each positional parameter for safe re-evaluation by the shell
  local args_quoted="${*:+ ${*@Q}}"

  # Create temporary files for capturing output
  local stdout_file stderr_file
  stdout_file=$(make_tmp_file) || throw "Failed to create temp file for stdout"
  stderr_file=$(make_tmp_file) || throw "Failed to create temp file for stderr"
  
  local execution_time_start
  put__now_millis execution_time_start || throw "Failed to get start time"

  echo "" >&2
  echo.dim "START:[${cmd:?}${args_quoted}] in [$PWD][\$\$:$$/$BASHPID] at [${execution_time_start} ms] wrapped by [eai2_capture_out]" >&2
  echo.dim "Capturing stdout to: ${stdout_file}" >&2
  echo.dim "Capturing stderr to: ${stderr_file}" >&2

  # Execute command with output capture
  if "${cmd:?}" "${@}" >"${stdout_file}" 2>"${stderr_file}"; then
    # Success case
    local execution_time_end
    put__now_millis execution_time_end || throw "Failed to get end time"

    local execution_time_diff
    execution_time_diff=$((execution_time_end - execution_time_start))

    print.dim "Success-Finished cmd=[${cmd:?}${args_quoted}], elapsed:[${execution_time_diff} ms], PWD:[$PWD][\$\$:$$/$BASHPID] STDOUT=[${stdout_file}] STDERR=[${stderr_file}]" >&2

    _execute__log_execution_time_to_tsv "${execution_time_start}" "${execution_time_diff}" "${cmd:?}" "${args_quoted}"
  else
    # Failure case
    local exit_code=$?

    if is_under_ai_agent; then
      # Under AI agent let's keep the output to a minimal so it can decide what to do,
      # and how to read the files, instead of dumping all of STDOUT/STDERR at it.
      echo.red "## Failed to run [${cmd:?}${args_quoted}] exit_code=[${exit_code}]" >&2
      echo.yellow "STDOUT=[${stdout_file}]" >&2
      echo.yellow "STDERR=[${stderr_file}]" >&2
    else
      # Regular run: This could be under build system which is quite nice to be able
      # to see the failures from the single failed log so we will dump the
      # STDOUT/STDERR contents.
      echo ""
      echo "--------------------------------------------------------------------------------"
      echo.red "## Failed to run [${cmd:?}${args_quoted}] will print output, and then throw." >&2
      echo.yellow "STDOUT=[${stdout_file}]" >&2
      echo.yellow "STDERR=[${stderr_file}]" >&2
      echo "" >&2
      echo.blue "### <STDOUT=[${stdout_file}]>" >&2
      echo '```txt' >&2
      cat "${stdout_file}" >&2
      echo '```' >&2
      echo.blue "</STDOUT=[${stdout_file}]>" >&2
      echo "" >&2
      echo.blue "### <STDERR=[${stderr_file}]>" >&2
      echo '```txt' >&2
      cat ${stderr_file} >&2
      echo '```' >&2
      echo.blue "</STDERR=[${stderr_file}]>" >&2
    fi

    # Throw with file paths only
    throw "Failed to run [${cmd:?}${args_quoted}] (exit code: ${exit_code}). STDOUT=[${stdout_file}] STDERR=[${stderr_file}]"
  fi

  echo "" >&2
}
export -f eai2_capture_out