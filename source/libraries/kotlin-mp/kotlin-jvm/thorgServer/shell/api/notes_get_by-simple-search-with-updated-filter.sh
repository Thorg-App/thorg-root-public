include "${THORG_SERVER:?}"/shell/common/util.sh

export DEFAULT_UPDATE_DATE_FILTER_FROM_INCLUSIVE="2024-07-26T00:00:00.000Z"
# shellcheck disable=SC2155
#
# Note: this should NOT grow into CLI. This is just for quick testing.
#       CLI should be done in a first class language like kotlin.
#
# ./call_thorg_notes_get_by_simple_search.sh "tm" | jq ".notes[]" -c
main() {
  local fuzzinessLevel="${FUZZY_LEVEL:-0}"

  local search_string="${1:-}"
  local updateDateFilter_fromInclusive="${2:-${DEFAULT_UPDATE_DATE_FILTER_FROM_INCLUSIVE:?}}"

  local maxResultCount="${3}"

  # -z: returns true when value is empty.
  if [[ -z "${maxResultCount}" ]]; then
    maxResultCount=${THORG_SERVER_MAX_RESULT_COUNT:?}
  fi

  thorg_server.util.curl_post /notes/get/by-search \
    "{\"searchString\": \"${search_string}\", \"fuzzinessLevel\": \"${fuzzinessLevel:?}\", \"maxResultCount\":${maxResultCount:?}, \"updateDateFilter\": {\"fromInclusive\": \"${updateDateFilter_fromInclusive:?}\"}}"
}

main "${@}" || exit 1
