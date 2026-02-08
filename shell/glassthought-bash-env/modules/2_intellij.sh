_intellij.silently_open(){
  echo.func "${@}"
  ei2_expect_non_zero is_in_docker

  local intellij_command="idea"
  shell.is_command_defined "${intellij_command:?}" || {
    # IntelliJ is not found on the path let's see if we can find it in common locations.
    intellij_command=""
    # This location is for the MAC
    put__set_if_file_exists intellij_command "/Applications/IntelliJ IDEA.app/Contents/MacOS/idea"
    # This is convention to install intellij on Linux.
    put__set_if_file_exists intellij_command "${HOME}/tools/idea/bin/idea"

    # -z: returns true when value is empty.
    if [[ -z "${intellij_command}" ]]; then
      throw "IntelliJ command not found. Please ensure IntelliJ IDEA is installed and the 'idea' command is available in your PATH."
    fi
  }

  echo.log "> ${intellij_command:?} ${@} > /tmp/idea_open_log_stdout 2> /tmp/idea_open_log_stderror &"
  "${intellij_command:?}" "${@}" > /tmp/idea_open_log_stdout 2> /tmp/idea_open_log_stderror &

  # Optional extension point for post-open actions.
  if shell.is_command_defined _intellij.silently_open.ext.post_open; then
    _intellij.silently_open.ext.post_open "${@}"
  fi
}
define_pipe_wrapped_function intellij.silently_open _intellij.silently_open

intellij.open_file_at_line(){
  local file="${1:?file to open in IntelliJ.}"
  local line="${2:?line to open in IntelliJ.}"

  echo "Opening file ${color_green:?}${file:?}:${line:?}${color_reset:?} in IntelliJ."

  _intellij.silently_open --line "${line:?}" "${file:?}"
}
export -f intellij.open_file_at_line
