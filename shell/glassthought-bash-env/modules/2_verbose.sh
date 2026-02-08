# VERBOSE environment variable to toggle verboseness of commands
# across commands. Especially useful when we have optional arguments
# and adding --verbose flag would make the shell much more complex.
# (by having to distinguish between the two types of arguments
#  optional or flags)

# When nothing is set:
# mac> is_verbose && echo yes || echo no
# no
#
# When VERBOSE is set to TRUE (0)
# mac> export VERBOSE=0
# mac> is_verbose && echo yes || echo no
# yes
is_verbose(){
  if [[ "${VERBOSE:-}" == "${TRUE:?}" ]]; then
    return "${TRUE:?}"
  else
    return "${FALSE:?}"
  fi
}
export -f is_verbose

set.verbose.true(){
  export VERBOSE="${TRUE:?}"
}
export -f set.verbose.true

set.verbose.false(){
  export VERBOSE="${FALSE:?}"
}
export -f set.verbose.false
