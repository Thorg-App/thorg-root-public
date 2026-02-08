# This is mean to be ran in subshells for specific use cases like
# [too-many-env-variables](thorg://notes/1ezz4w4hc8iwe849d2daty1)
#
# Example use case
# ```bash
# (bash_unset_declared_functions; ./gradlew build)
# ```
# Note [Parenthesis Spawn a Subshell](http://www.glassthought.com/notes/yosnjiouxcyenwu8sdbiqy4)
#
# @AnchorPoint("anchor_point.ssiYe7DnJTyOeqbA4ZDNny7c")
bash_unset_declared_functions() {
  local counter=0 # Initialize counter

  # List all 'declare -F' functions, and unset them
  for func in $(declare -F | awk '{print $3}'); do
      unset -f "$func"
      ((counter++))  # Increment the counter
  done

  echo "Completed unsetting [$counter] functions from environment."
}
export -f bash_unset_declared_functions

# This is useful when environment is too heavy.
#
# Related: [too-many-env-variables](thorg://notes/1ezz4w4hc8iwe849d2daty1)
bash_unset_dot_functions() {
  local counter=0 # Initialize counter

  # List all 'declare -F' functions, filter for those containing a dot, and unset them
  for func in $(declare -F | awk '{print $3}' | grep '\.'); do
      unset -f "$func"
      ((counter++))  # Increment the counter
  done

  echo_log "Completed unsetting [$counter] functions from environment that contained a dot."
}
export -f bash_unset_dot_functions
