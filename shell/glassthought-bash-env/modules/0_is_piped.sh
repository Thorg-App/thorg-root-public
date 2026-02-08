is_input_from_terminal() {
  # [Detecting Output Destination in CLI Programs](http://www.glassthought.com/notes/cyk6f2265gn3jz66k1js5e9)
  if [ -t 0 ]; then
    return 0
  else
    return 1
  fi
}
export -f is_input_from_terminal

is_piped() {
  is_piped_in
}
export -f is_piped

#######################################
# Check if stdout is connected to a terminal
#
# This function determines whether standard output (file descriptor 1)
# ([File Descriptor](http://www.glassthought.com/notes/4hnzr3ejvlq8n0jvhrbp17m))
# is connected to a terminal/TTY or is being redirected/piped/captured.
# Useful for deciding whether to use colors, interactive features, or
# format output differently based on the execution context.
#
#
#
# Globals:
#   None
#
# Arguments:
#   None
#
# Returns:
#   0 (success) if stdout is a terminal
#   1 (failure) if stdout is redirected, piped, or captured
#
# Examples:
#   # Basic usage
#   if is_stdout_a_terminal; then
#       echo -e "\033[32mColored output\033[0m"
#   else
#       echo "Plain output"
#   fi
#
#   # Using with command substitution
#   is_stdout_a_terminal && echo "Interactive" || echo "Non-interactive"
#
#   # Different contexts:
#   ./script.sh              # Returns 0 (terminal)
#   ./script.sh | cat        # Returns 1 (piped)
#   output=$(./script.sh)    # Returns 1 (captured)
#   ./script.sh > file.txt   # Returns 1 (redirected)
#######################################
is_stdout_a_terminal() {
    [ -t 1 ]
}
export -f is_stdout_a_terminal