#!/usr/bin/env bash

# Base64 URL encoding/decoding without padding per RFC 4648 Section 5.
# Uses URL-safe alphabet (- and _ instead of + and /) without padding.

base64_url_encode_no_padding() {
  local input="${1}"
  [[ -n "${1+x}" ]] || throw "1: input (required, can be empty string)"

  if [[ -z "${input}" ]]; then
    echo ""
    return 0
  fi

  printf '%s' "${input}" | base64 | tr '+/' '-_' | tr -d '=' | tr -d '\n'
  echo
}
export -f base64_url_encode_no_padding

base64_url_decode_no_padding() {
  local encoded="${1}"
  [[ -n "${1+x}" ]] || throw "1: encoded (required, can be empty string)"

  if [[ -z "${encoded}" ]]; then
    echo ""
    return 0
  fi

  # Calculate padding needed (base64 requires length divisible by 4)
  local mod=$((${#encoded} % 4))
  local padding=""
  if [[ ${mod} -eq 2 ]]; then
    padding="=="
  elif [[ ${mod} -eq 3 ]]; then
    padding="="
  fi

  # Convert URL-safe chars back to standard base64 and decode
  printf '%s' "${encoded}${padding}" | tr -- '-_' '+/' | base64 -d
  echo
}
export -f base64_url_decode_no_padding
