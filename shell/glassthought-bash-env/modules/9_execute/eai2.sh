# eai version 2, simpler faster version without temporary files.
#
# ## Single string commands not supported by design
# ```bash
#   eai2 "echo hello world"   # ⚠️ Will fail
# ```
#
# Instead do:
# ```bash
#   eai2 echo hello world
# ```
#
# Optional Flags:
# --run-in-script-dir: Runs the command in the directory where the passed in script is located.
#                      NOTE: this must be used only when the first argument is a script path.
#                      When this is set to true we WILL come back to the starting directory after
#                      successful execution. We will NOT come back if execution fails.
eai2(){
  args.throw.if_unknown_flags "--run-in-script-dir" "${@}"
  local run_in_script_dir shift_count
  args.put__named_flag_value "--run-in-script-dir" run_in_script_dir "${@}"
  args.put__named_flags_count shift_count "${@}"
  shift "${shift_count:?}"

  local start_dir="${PWD:-}"
  # We do NOT want to come back by default
  local should_come_back_to_start_dir=${FALSE:?}

  local cmd="${1}"
  shift
  verify_not_empty "${cmd:-}" "cmd_or_script_to_execute" </dev/null

  if is_true "${run_in_script_dir:-}"; then
    should_come_back_to_start_dir=${TRUE:?}

    local script="${cmd:-}"
    if [[ ! -f "${script:-}" ]]
    then
    	throw "[--run-in-script-dir] was used with [eai2] while [${script:-}] does NOT exists."
    fi

    # change directory to the script location
    local script_dir
    script_dir="$(cd "$(dirname "${script:?}")" && pwd)" || throw "Failed to resolve directory of [${script:?}]"

    cdi "${script_dir:?}"
    cmd="./$(basename "${script}")"
  fi

  local execution_time_start
  put__now_millis execution_time_start || throw "Failed to get start time"

  echo "" >&2

  # [Argument Display with ${*@Q} (Not for ReExecution)](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
  #
  # Construct quoted argument string only if arguments exist
  # Format: " 'arg1' 'arg2'" (note leading space) or empty string if no args
  # - ${*:+...} expands to "..." only when $* is non-empty, otherwise empty string
  # - ${*@Q} quotes each positional parameter for safe re-evaluation by the shell
  local args_quoted="${*:+ ${*@Q}}"

  echo.dim "START:[${cmd:?}${args_quoted}] in [$PWD][\$\$:$$/$BASHPID] at [${execution_time_start} ms] wrapped by [eai2]" >&2
  export GT__EAI2__LAST_CMD_WITH_ARGS="${cmd:?}${args_quoted}"
  "${cmd:?}" "${@}" || throw "Failed to run [${cmd:?}${args_quoted}]"

  local execution_time_end
  put__now_millis execution_time_end || throw "Failed to get end time"

  local execution_time_diff
  execution_time_diff=$((execution_time_end - execution_time_start))

  print.dim "Success-Finished cmd=[${cmd:?}${args_quoted}], elapsed:[${execution_time_diff} ms], PWD:[$PWD][\$\$:$$/$BASHPID]" >&2
  _execute__log_execution_time_to_tsv "${execution_time_start}" "${execution_time_diff}" "${cmd:?}" "${args_quoted}"
  echo "" >&2

  if is_true "${should_come_back_to_start_dir:-}"; then
    cdi "${start_dir:?}"
  fi
}
export -f eai2


eai2_quiet_if_in_agent(){
  local cmd="${1:?cmd}"
  shift
  local execution_time_start
  put__now_millis execution_time_start || throw "Failed to get start time"

  # echo "" >&2

  # [Argument Display with ${*@Q} (Not for ReExecution)](http://www.glassthought.com/notes/ydphlsbnwfhuh0h2n0dq2j8)
  #
  # Construct quoted argument string only if arguments exist
  # Format: " 'arg1' 'arg2'" (note leading space) or empty string if no args
  # - ${*:+...} expands to "..." only when $* is non-empty, otherwise empty string
  # - ${*@Q} quotes each positional parameter for safe re-evaluation by the shell
  local args_quoted="${*:+ ${*@Q}}"

  echo.log "START:[${cmd:?}${args_quoted}] in [$PWD][\$\$:$$/$BASHPID] at [${execution_time_start} ms] wrapped by [eai2]" >&2
  export GT__EAI2__LAST_CMD_WITH_ARGS="${cmd:?}${args_quoted}"
  "${cmd:?}" "${@}" || throw "Failed to run [${cmd:?}${args_quoted}]"

  local execution_time_end
  put__now_millis execution_time_end || throw "Failed to get end time"

  local execution_time_diff
  execution_time_diff=$((execution_time_end - execution_time_start))

  echo.log "Success-Finished cmd=[${cmd:?}${args_quoted}], elapsed:[${execution_time_diff} ms], PWD:[$PWD][\$\$:$$/$BASHPID]" >&2
  _execute__log_execution_time_to_tsv "${execution_time_start}" "${execution_time_diff}" "${cmd:?}" "${args_quoted}"
}
export -f eai2_quiet_if_in_agent