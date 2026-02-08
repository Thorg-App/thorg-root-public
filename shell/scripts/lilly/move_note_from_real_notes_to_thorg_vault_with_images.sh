#!/usr/bin/env bash

# Move a note and all its assets from realnotes to thorg-vault-private
# Usage: move_note_to_thorg "/path/to/note.md"



main() {
  local note_path="$1"
  local SOURCE_VAULT="${LILLY_PRIVATE_VAULT:?}"
  local TARGET_VAULT="${THORG_VAULT:?}"

  # Validate input
  if [[ -z "$note_path" ]]; then
      echo "Error: No note path provided. Provide the full path to note like, when calling this script. Usage:"
      echo.green "lilly.real_notes.move_note_to_thorg_vault_with_images \"/path/to/note_to_move.md\""
      return 1
  fi

  ${THORG_ROOT:?}/shell/scripts/note/move_note_from_one_vault_to_another_with_image_copy.sh "${SOURCE_VAULT:?}" "${TARGET_VAULT:?}" "${note_path:?}"
}

main "${@}"
