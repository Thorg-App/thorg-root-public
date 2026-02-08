include "${THORG_SERVER:?}"/shell/common/util.sh

# Example usage:
#
# Get a single payload (last note):
# ./call_thorg_notes_get_all.sh | jq -c .notes[]  | tail -n 1 | jq
#
# Get a single payload's (last note) markdown rendered with bat (prettier cat):
# ./call_thorg_notes_get_all.sh | jq -c .notes[]  | tail -n 1 | jq ".md" --raw-output | bat
main() {
  thorg_server.util.curl_post /notes/get/all
}

main "${@}" || exit 1
