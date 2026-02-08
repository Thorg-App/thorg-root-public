# Created: 11/28/25
verify_not_empty() {
  if is_piped_in; then
    local optional_extra_fail_msg="${*:-}"
    local input
    input="$(cat)"

    if [[ -z "${input}" ]]; then
      throw "Expected non-empty input from pipe, but got empty input. fail_msg=[${optional_extra_fail_msg:-}]"
    fi
  else
    local var_to_check="${1:-}"
    local optional_extra_fail_msg="${2:-}"

    if [[ -z "${var_to_check}" ]]; then
      throw "Expected non-empty variable, but got empty variable. fail_msg=[${optional_extra_fail_msg:-}]"
    fi
  fi
}
export -f verify_not_empty
