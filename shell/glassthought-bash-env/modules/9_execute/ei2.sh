# Execute or Interrupt V2
#
# Executes the given command and 'throw's if command returns non zero return code.
ei2(){
  local cmd="${1:?cmd}"
  shift
  local execution_time_start
  put__now_millis execution_time_start || throw "Failed to get start time"

  # [Argument Display with ${*@Q} (Not for ReExecution)](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
  #
  # Construct quoted argument string only if arguments exist
  # Format: " 'arg1' 'arg2'" (note leading space) or empty string if no args
  # - ${*:+...} expands to "..." only when $* is non-empty, otherwise empty string
  # - ${*@Q} quotes each positional parameter for safe re-evaluation by the shell
  local args_quoted="${*:+ ${*@Q}}"

  "${cmd:?}" "${@}" || throw "Failed to run [${cmd:?}${args_quoted}] in PWD=[$PWD][\$\$:$$/$BASHPID]"

  local execution_time_end
  put__now_millis execution_time_end || throw "Failed to get end time"

  local execution_time_diff
  execution_time_diff=$((execution_time_end - execution_time_start))

  _execute__log_execution_time_to_tsv "${execution_time_start}" "${execution_time_diff}" "${cmd:?}" "${args_quoted}"
}
export -f ei2


ei2_expect_non_zero(){
  local cmd="${1:?cmd}"
  shift

  local args_quoted="${*:+ ${*@Q}}"

  "${cmd:?}" "${@}" && throw "Expected [${cmd:?}${args_quoted}] in PWD=[$PWD][\$\$:$$/$BASHPID] to NOT return 0 but it did."
}
export -f ei2_expect_non_zero
alias ei2false=ei2_expect_non_zero