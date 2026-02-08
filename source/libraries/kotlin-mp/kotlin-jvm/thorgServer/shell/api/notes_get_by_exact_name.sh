include "${THORG_SERVER:?}"/shell/common/util.sh

main() {
  local note_name
  note_name="${1:?note-name (without .md extension) example=["${EXAMPLE_NOTE_NAME:?}"]i}"

  thorg_server.util.curl_post /notes/get/by-exact-name \
    "{\"noteName\": \"${note_name:?}\"}"
}

main "${@}" || exit 1
