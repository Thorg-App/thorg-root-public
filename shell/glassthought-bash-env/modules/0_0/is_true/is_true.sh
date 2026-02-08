# created: 2025-11-20
is_true() {
  if [[ "${1}" == "${TRUE:?}" ]] || [[ "${1}" == "true" ]]; then
    return 0
  else
    return 1
  fi
}
export -f is_true

is_not_true() {
  if is_true "${1}"; then
    return 1
  else
    return 0
  fi
}
export -f is_not_true