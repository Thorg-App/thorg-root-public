format_lookup_request(){
  local lookupString="${1}"
  local maxResultCount="${2}"

  # -z: returns true when value is empty.
  if [[ -z "${lookupString}" ]]; then
    throw "?arg1 lookup string is required Example: ^tm"
  fi

  # -z: returns true when value is empty.
  if [[ -z "${maxResultCount}" ]]; then
    maxResultCount=${THORG_SERVER_MAX_RESULT_COUNT:?}
  fi

  echo "{\"lookupString\": \"${lookupString:?}\", \"maxResultCount\":${maxResultCount:?}}"
}
