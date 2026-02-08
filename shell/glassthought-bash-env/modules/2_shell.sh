
# Works with
# - apps on the PATH
# mac> shell.is_command_defined java && echo yes || echo no
# yes
#
# - functions in shell
# mac> shell.is_command_defined shell.is_command_defined && echo yes || echo no
# yes
#
# - aliases in shell
# mac> shell.is_command_defined nfo && echo yes || echo no
# yes
#
# - commands that don't exist
# mac> shell.is_command_defined i-dont-exist && echo yes || echo no
# no
shell.is_command_defined(){
  type "${1:?command to check}" &> /dev/null && return 0 || return 1
}
export -f shell.is_command_defined

shell.verify_command_is_defined(){
  if ! shell.is_command_defined "${1:?command to check}"; then
    throw "Command [${1}] is not defined."
  fi
}
export -f shell.verify_command_is_defined
