main() {
  local note_name
  note_name="${1:?note-name (without .md extension)}"

  "${THORG_SERVER:?}"/shell/api/notes_get_children.sh "${note_name:?}" \
  | jq ".notes[].name" -r \
  | while read note_name
  do
    echo "![[$note_name]]"
  done
}

main "${@}" || exit 1
