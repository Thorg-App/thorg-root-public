throw.if_piped_in() {
  # Check if input is coming from a pipe
  if is_piped; then
    throw "Input detected from pipe, not allowed. $*"
  fi
}
export -f throw.if_piped_in



# throw is if the expected count of arguments does not match.
#
# throw.if_wrong_arg_count EXPECTED_ARG_COUNT "${@}"
throw.if_wrong_arg_count() {
  # Validate first argument exists
  if [ $# -eq 0 ]; then
    throw "Error: throw.if_wrong_arg_count requires expected count as first argument"
  fi

  local expected="${1}"

  # Validate first argument is a number
  if ! [[ "$expected" =~ ^[0-9]+$ ]]; then
    throw "Error: Expected count must be a number, got: $expected"
  fi

  shift
  local actual=$#

  if [ "$actual" -ne "$expected" ]; then
    throw "Error: Expected [$expected] argument(s), but received [$actual]: [$@]"
  fi
}
export -f throw.if_wrong_arg_count


throw.if_not_piped(){
  # Check if input is coming from a pipe
  if ! is_piped; then
    throw "No input detected from pipe."
  fi
}
export -f throw.if_not_piped