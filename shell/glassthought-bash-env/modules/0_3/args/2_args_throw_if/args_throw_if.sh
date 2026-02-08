args.throw.if_any_args(){
  # Allow a single empty argument to pass through
  if [ $# -eq 1 ] && [ -z "${1:-}" ]; then
    return 0
  fi

  if [ $# -gt 0 ]; then
    throw "Error: No arguments expected, but received: $@" >&2
  fi
}
export -f args.throw.if_any_args

# args.throw.if_none "What is expected" "${@}"
args.throw.if_none() {
  local what_is_expected="${1:?what_is_expected}"
  shift

  if [ $# -eq 0 ]; then
    throw "Error: Expected arguments, but received none. [${what_is_expected:?}]" 1>&2
  fi
}
export -f args.throw.if_none
