# [Args Flag](http://www.glassthought.com/notes/2wpn8bxmntlv068dfoys8ff)
# @AnchorPoint("anchor_point.TtIWM1Vf6p1ZLw4phSxNrPdO.E")
#
# Returns true if there is a named arg false otherwise.
#
# @param arg_name to check for existence in the arguments, must start with --
#
# args.has_named_flag --some-flag "$@"
#
# Refer to ./help.md on usage.
args.has_named_flag() {
  args.if_help_display_and_stop "${@}"

  local arg_name="$1"
  shift
  [[ -n "${arg_name:-}" ]] || throw "arg_name is required as first argument."
  [[ "${arg_name}" == "--"* ]] || throw "arg_name must start with [--]"

  for arg in "$@"; do
      if [[ "$arg" == "${arg_name}" ]]; then
          return 0
      elif [[ "$arg" != "--"* ]]; then
          # ⚠️ flags are expected to come before other arguments.
          # Hit a non-flag argument, stop searching
          return 1
      fi
  done

  return 1
}
export -f args.has_named_flag


args.put__named_flag_value(){
  args.if_help_display_and_stop "${@}"

  local flag_name="${1:?flag_name}"
  [[ "${flag_name}" == "--"* ]] || throw "flag_name must start with [--]"

  local -n _out_flag="${2:?name of external variable}"
  shift 2


  if args.has_named_flag "${flag_name:?}" "${@}"; then
    _out_flag="${TRUE:?}"
  else
    _out_flag="${FALSE:?}"
  fi
}
export -f args.put__named_flag_value

# Gets the count of named flags.
#
# Refer to ./help.md on usage.
args.put__named_flags_count(){
  args.if_help_display_and_stop "${@}"

  local -n _out_count="${1:?name of external variable}"
  shift

  _out_count=0
  for arg in "${@}"; do
    if [[ "${arg}" == --* ]]; then
      _out_count=$((_out_count + 1))
    else
      # ⚠️ flags are expected to come before other arguments.
      # Hit a non-flag argument, stop counting
      return 0
    fi
  done
}
export -f args.put__named_flags_count

# Validates that only known flags are used in the argument list.
# Flags must come before other arguments.
#
# @param allowed_flags Space-separated string of allowed flags (must start with --)
# @param "$@" The actual command line arguments to validate
#
# ```
#  args.throw.if_unknown_flags "--flag1 --flag2" "${@}"
#  local should_1 should_2 shift_count
#  args.put__named_flag_value "--flag1" should_1 "${@}"
#  args.put__named_flag_value "--flag2" should_2 "${@}"
#  args.put__named_flags_count shift_count "${@}"
#  shift "${shift_count:?}"
# ```
args.throw.if_unknown_flags() {
  local allowed_flags="${1:?allowed_flags is required as first argument}"
  shift

  # Validate that all allowed flags start with --
  # Note: uses word-splitting behavior to iterate over flags (notice we didn't quote allowed_flags)
  for flag in ${allowed_flags}; do
    [[ "${flag}" == "--"* ]] || throw "All allowed flags must start with [--], got: ${flag}"
  done

  for arg in "$@"; do
    if [[ "$arg" == --* ]]; then
      # Check if this flag exists in the allowed list.
      #
      # Spaces around the flag prevent partial matches (e.g., "--verb" matching "--verbose")
      if [[ ! " ${allowed_flags} " =~ " ${arg} " ]]; then
        throw "Unknown flag: [${arg}]. Allowed flags: [${allowed_flags}]"
      fi
    else
      # ⚠️ flags are expected to come before other arguments.
      # Hit a non-flag argument, stop checking
      return 0
    fi
  done
}
export -f args.throw.if_unknown_flags