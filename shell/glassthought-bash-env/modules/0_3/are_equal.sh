# Created: 12/3/25
_are_equal(){
  if [[ "$#" -ne 2 ]]; then
      throw "Usage: are_equal <value1> <value2>"
  fi

  if [[ "$1" = "$2" ]]; then
      return 0  # Equal
  else
      return 1  # Not equal
  fi
}
export -f _are_equal

are_equal_piped() {
  throw.if_not_piped
  _are_equal "${1:?}" "$(cat)"
}

are_equal() {
  _are_equal "${@}"
}
export -f are_equal

# Created: 12/3/25
_are_not_equal() {
  if [[ "$#" -ne 2 ]]; then
      throw "Usage: are_not_equal <value1> <value2>"
  fi

  if [[ "$1" != "$2" ]]; then
      return 0  # Not equal
  else
      return 1  # Equal
  fi
}
export -f _are_not_equal

are_not_equal() {
  if is_piped_in; then
    if [[ "$#" -ne 1 ]]; then
      throw "Usage: [cmd | are_not_equal <value1>]"
    fi
    _are_not_equal "${1:?}" "$(cat)"
  else
    _are_not_equal "${@}"
  fi
}
export -f are_not_equal