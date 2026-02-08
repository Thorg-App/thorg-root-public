include "${THORG_SERVER:?}"/shell/common/util.sh
include "${THORG_SERVER:?}"/shell/common/util_lookup.sh

# shellcheck disable=SC2155
#
# Note: this should NOT grow into CLI. This is just for quick testing.
#       CLI should be done in a first class language like kotlin.
#
# Example usage:
#
# mac> ./call_thorg_notes_get_by_lookup.sh "^tm" | jq ".notes[]" -c | count
#     531
main() {
  thorg_server.util.curl_post /notes/get/by-lookup "$(format_lookup_request "${@}")"
}

main "${@}" || exit 1
