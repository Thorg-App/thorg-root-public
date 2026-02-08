# Prompts the user for a yes/no confirmation and returns the result.
#
# Uses </dev/tty to read directly from the terminal, which allows this function
# to work correctly even when stdin is redirected (e.g., inside a while-read loop
# processing file input, or when called from a pipeline).
#
# Arguments:
#   $@ - The prompt message to display (required)
#
# Returns:
#   0 - User answered yes (y/Y)
#   1 - User answered no (n/N), or no prompt was provided
#
# Example:
#   if cli.ask_yes_no "Delete all files?"; then
#     rm -rf ./data
#   fi
#
#   # Works inside redirected loops:
#   while read -r file; do
#     cli.ask_yes_no "Process $file?" && process "$file"
#   done < file_list.txt
cli.ask_yes_no() {
  # [is_stdout_a_terminal] did not work well as it over-triggers, if we are with running a function in "$()"
  # Then this check will trigger while in reality we can get user input from this context.
  # Hence, commenting this safety check out for now, until we have a more targetted way
  # to detect that [cli.ask_yes_no] is bound to be stuck.
  #
  #  is_stdout_a_terminal || throw "[cli.ask_yes_or_no] was called in a non-interactive context. This can easily cause the execution to be stuck as there is no user to answer the prompt. Hence we are throwing an error here. [is_stdout_a_terminal] must be true to ask user for input."

  if [[ -z "${1}" ]]; then
    {
      print.green "${FUNCNAME[0]}"
      echo ": given prompt. Asks user for yes or no answer."
      echo ""
      echo "NO-OP. Example call:"
      echo.green "${FUNCNAME[0]} \"Do you want to continue?\""
    } >&2

    return 1
  fi

  while true; do
    read -p "${*} (y/n): ${color_reset:?}" yn  </dev/tty

    case $yn in
    [Yy]*) return 0 ;;
    [Nn]*) return 1 ;;
    *) echo "Please answer y or n." >&2 ;;
    esac
  done
}
export -f cli.ask_yes_no

cli.ask_yes_or_no() {
  cli.ask_yes_no "${@}"
}
export -f cli.ask_yes_or_no
