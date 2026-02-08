include "${THORG_SERVER:?}"/shell/common/util.sh

# [getVaultChoicesForNoteCreation](thorg://notes/3ak6qe14ku47jnl6dn3q743)
#
# @AnchorPoint("anchor_point.FkeboJrle9yqG9NwoVghef6i.E")
main() {
  local note_name
  note_name="${1:?note-name (without .md extension) example=[\"${EXAMPLE_NOTE_NAME:?}\"]}"

  thorg_server.util.curl_post /note-creation/get-vault-choices \
    "{\"noteName\": \"${note_name:?}\"}"
}

main "${@}" || exit 1
