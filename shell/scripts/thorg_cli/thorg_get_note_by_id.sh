#!/usr/bin/env bash

# thorg_cli.notes.get.by_id.sh
# Usage: ./thorg_cli.notes.get.by_id.sh <note_id>
main() {
  if [ -z "$1" ]; then
      echo "Error: Note ID is required" >&2
      echo "Usage: $0 <note_id>" >&2
      exit 1
  fi

  NOTE_ID="$1"

  curl --request POST \
      http://localhost:${THORG_SERVER_PORT:?}/notes/get/by-id \
      --header "Content-Type: application/json" \
      --silent \
      --data "{\"id\":\"$NOTE_ID\"}"
}

main "${@}"
