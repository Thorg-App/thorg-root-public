include "${THORG_SERVER:?}"/shell/common/util.sh
include "${THORG_SERVER:?}"/shell/common/util_lookup.sh

main() {
  local out_path="${DESKTOP:?DESKTOP env variable not set}"/mm_notes.mm

  local lookup_request
  lookup_request=$(format_lookup_request "${@}")
  echo.dim "Lookup Request:" >&2
  echo.dim "${lookup_request:?}" >&2

  local result
  result="$(thorg_server.util.curl_post /notes/get/as/free-mind/by-lookup "${lookup_request:?}")"

  echo "${result:?}" | jq ".freeMindMapContent" --raw-output > "${out_path:?}"
  echo.green "FreeMind map saved to ${out_path:?}"

  open -a MindNode "${out_path:?}"
}

main "${@}" || exit 1
