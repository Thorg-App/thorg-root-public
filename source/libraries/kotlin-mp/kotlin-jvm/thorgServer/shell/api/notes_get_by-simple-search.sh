include "${THORG_SERVER:?}"/shell/common/util.sh

# shellcheck disable=SC2155
#
# Note: this should NOT grow into CLI. This is just for quick testing.
#       CLI should be done in a first class language like kotlin.
#
# ./call_thorg_notes_get_by_simple_search.sh "tm" | jq ".notes[]" -c
main() {
  local fuzzinessLevel="${FUZZY_LEVEL:-0}"

  local maxResultCount="${2}"

  # -z: returns true when value is empty.
  if [[ -z "${maxResultCount}" ]]; then
    maxResultCount=${THORG_SERVER_MAX_RESULT_COUNT:?}
  fi

  thorg_server.util.curl_post /notes/get/by-search \
    "{\"searchString\": \"${1:?search string}\", \"fuzzinessLevel\": \"${fuzzinessLevel:?}\", \"maxResultCount\":${maxResultCount:?}}"
}

main "${@}" || exit 1
