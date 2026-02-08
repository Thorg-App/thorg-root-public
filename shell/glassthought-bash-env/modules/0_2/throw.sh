# _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:
#
# When set to $TRUE: it will not interrupt the script, but will only exit the script.
# Default: $FALSE (interrupt the script).
#
# This exists mainly for build automation to avoid interrupting the parent process.
#
# [_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY](thorg://notes/p90wgpmnwcn329y29nv81yh)
env.set_env_var_if_empty "_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY" "${FALSE:?}"

# WHEN '_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY' is set to true. This will be the exit
# error code that is used to exit. By default setting to 3 to signal unexpected
# runtime error.
env.set_env_var_if_empty "_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE" 3

interrupt_quietly(){
  if [[ $# -gt 0 ]]; then
    echo.yellow "[interrupt_quietly]: $@" >&2
  fi

  if [[ "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:?}" == "${TRUE:?}" ]]; then
      echo.log "Exiting without interrupting the parent process. (_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY})"
  else
      # Send SIGINT to our entire process group.
      kill -INT 0

      # Explicitly target the script's process group. (redundant-but-safe way)
      kill -INT -$$

      # Even though this is interrupting quietly, we still want to show the
      # that interruption failed to the user (we should not reach this in regular
      # operation).
      >&2 echo.red "Interrupting failed. We will now 'exit 1' to make sure we aren't continuing with a failed state."
  fi

  # _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY==$FALSE (Default) flow:
  # Exit is added for making this interrupt work with pipes.
  # While in regular flow (non pipe flow) the interrupt will
  # stop us reaching this exit, and hence wont close our running shell.
  #
  # _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY==$TRUE flow:
  # we are going to go straight to this exit, as we don't want to interrupt
  # the parent process.
  exit "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}"
}
export -f interrupt_quietly

# Interrupt current process without quitting the current shell.
#
# This is useful to be able to write methods that can halt a process without
# exiting the current shell.
#
# For example allows writing verify methods that don't have to be checked
# for return codes, or allowing getting some value from a function captured
# without having to be concerned about the return code.
#
# Further documentation: https://www.glassthought.com/notes/tjajxxsqb4u6fpousg23w29/
interrupt(){
  if [[ "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:?}" == "${TRUE:?}" ]]; then
    echo.log.red "Exiting (Instead of interrupt): [${*}]"
  else
    # >&2 reference: https://stackoverflow.com/a/23550347/7858768, redirects the
    # output to stderr instead of stdout. So that when we interrupt the process
    # within subshell that are captured by some other process, we display the
    # interrupt message to stderr (instead of the echo.red being captured).
    echo.log.red "Interrupting: [${*}]"
  fi

  echo.log.yellow "FunctionChain: $(function_chain)"
  echo.log.yellow "PWD: [$PWD]"
  echo.log.yellow "PID    : [$$]"
  echo.log.yellow "BASHPID: [$BASHPID]"

  interrupt_quietly
}
export -f interrupt

throw(){
  # This is most useful when we are running scripts with _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=0
  _gt.throw.if_log_error_file_is_there_log_error "$*"

  interrupt "${*}"
}
export -f throw
