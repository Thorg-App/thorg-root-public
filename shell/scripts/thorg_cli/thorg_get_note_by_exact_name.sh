#!/usr/bin/env bash

# thorg_get_note_by_exact_name.sh
# Usage: ./thorg_cli.notes.get.by_exact_name.sh <note_name>
# Note: Pass the note name WITHOUT the .md extension

main() {
  if [ -z "$1" ]; then
      echo "Error: Note name is required" >&2
      echo "Usage: $0 <note_name>" >&2
      echo "  note_name: The exact name of the note WITHOUT .md extension" >&2
      echo "Example: $0 t.doc.internal.kotlin.libs.our.jvm.thorgServer.ThorgBackendConfig" >&2
      exit 1
  fi

  local NOTE_NAME="$1"

  local json=$(jq -nc \
    --arg name "$NOTE_NAME" \
    '{
      noteName: $name
    }')

  curl --request POST \
      http://localhost:${THORG_SERVER_PORT:?}/notes/get/by-exact-name \
      --header "Content-Type: application/json" \
      --silent \
      --data "$json"
}

main "${@}"