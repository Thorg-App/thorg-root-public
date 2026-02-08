# Gets the directory of the calling script without spawning a subshell.
#
# Usage:
#   put__script_dir <var_name>
#
# Arguments:
#   var_name - Name of the variable to set with the script's directory path
#
# ## Name ref usage
# This function uses bash nameref to directly set the caller's variable, avoiding
# the performance overhead of command substitution $().
# [Name Reference Functions for Performance Improvement](http://www.glassthought.com/notes/stvjhf6wransy3il2qpbibv)
#
# Example:
# ```
#   local script_dir
#   put__script_dir script_dir
#   echo "Script is located in: $script_dir"
#   source "$script_dir/config.sh"
# ```
#
# Note: Requires Bash 4.3+ for nameref support
put__script_dir() {
  local -n __out="${1:?name of variable to store script directory}"

  local script_path="${BASH_SOURCE[1]}"
  __out="$(cd "$(dirname "$script_path")" && pwd)"
}
export -f put__script_dir