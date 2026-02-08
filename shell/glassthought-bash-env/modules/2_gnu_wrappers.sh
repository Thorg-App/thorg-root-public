# Helper method for making GNU wrapped functions such as:
#
# gnu_sed(){
#  # Check if the system is macOS
#  if is_mac; then
#    # Install GNU sed (gsed) if it's not already installed
#    install_if_missing gnu-sed gsed
#
#    # Use gsed for macOS
#    gsed "${@:?}"
#  else
#    # Use the default sed on non-macOS systems
#    sed "${@:?}"
#  fi
# }
#
# This method encapsulates the logic for checking if we are on MAC and
# installing the necessary method. Look at 'gnu_date' for example usage.
_gnu_func_runner(){
  local unprefixed_command="${1:?unprefixed_command example=[date]}"
  local g_prefixed_command="${2:?g_prefixed_command example=[gdate]}"
  local what_to_install_on_mac="${3:?what_to_install_on_mac example=[coreutils]}"

  # Shift out the arguments that we have recorded.
  shift
  shift
  shift

  if is_mac; then
    install_if_missing "${what_to_install_on_mac:?}" "${g_prefixed_command:?}"

    "${g_prefixed_command:?}" "${@:?}"
  else
    "${unprefixed_command:?}" "${@:?}"
  fi
}
export -f _gnu_func_runner

gnu_readlink(){
  _gnu_func_runner readlink greadlink coreutils "${@}"
}
export -f gnu_readlink

gnu_stat(){
  _gnu_func_runner stat gstat coreutils "${@:?}"
}
export -f gnu_stat

gnu_patch(){
  _gnu_func_runner patch gpatch gpatch "${@:?}"
}
export -f gnu_patch

gnu_date(){
  _gnu_func_runner date gdate coreutils "${@:?}"
}
export -f gnu_date

now_millis(){
  local now
  put__now_millis now
  echo "${now:?}"
}
export -f now_millis

# Sets a variable to the current time in milliseconds without spawning a subshell.
#
# This function uses bash nameref to directly set the caller's variable, avoiding
# the performance overhead of command substitution $().
#
# Usage:
#   put__now_millis <var_name>
#
# Arguments:
#   var_name - Name of the variable to set with the current time in milliseconds
#
# Example:
# ```
#   # local usage is optional but recommended for scope, otherwise variables will be global
#   local start_time end_time
#
#   put__now_millis start_time
#   do_something
#   put__now_millis end_time
#   echo "Operation took $((end_time - start_time))ms"
# ```
#
# [Name Reference Functions](http://www.glassthought.com/notes/stvjhf6wransy3il2qpbibv)
#
# Note: Requires Bash 4.3+ for nameref support
# Note: Requires Bash 5+ for EPOCHREALTIME
put__now_millis() {
  # $1 is the NAME of the variable to set
  local -n __out="${1:?variable name (nameref) that we want this function to modify}"

  if [[ -n "${EPOCHREALTIME}" ]]; then
    local epoch_micro="${EPOCHREALTIME//.}"
    __out="$((epoch_micro / 1000))"
  else
    __out="$(gnu_date +%s%3N)" || throw "put__now_millis: Failed to [gnu_date +%s%3N]"
  fi
}
export -f put__now_millis

gnu_awk(){
  # Check if the system is macOS
  if is_mac; then
    # Install GNU awk (gawk) if it's not already installed
    install_if_missing gawk gawk;
    # Use gawk for macOS
    gawk "${@:?}";
  else
    # Use the default awk on non-macOS systems
    awk "${@:?}";
  fi
}
export -f gnu_awk

gnu_sed(){
  # Check if the system is macOS
  if is_mac; then
    # Install GNU sed (gsed) if it's not already installed
    install_if_missing gnu-sed gsed

    # Use gsed for macOS
    gsed "${@:?}"
  else
    # Use the default sed on non-macOS systems
    sed "${@:?}"
  fi
}
export -f gnu_sed

gnu_find(){
  if is_mac; then
    install_if_missing findutils gfind

    gfind "${@:?}"
  else
    find "${@:?}"
  fi
}
export -f gnu_find
