include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  local note_name
  note_name="${1:?note-name (without .md extension)}"

  thorg_server.util.curl_post.get_notes /notes/get/descendents \
    "{\"noteName\": \"${note_name:?}\"}"
}

main "${@}" || exit 1
