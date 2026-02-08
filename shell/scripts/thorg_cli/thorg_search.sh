#!/usr/bin/env bash

# thorg_cli.note_previews.search.sh
# Usage: ./thorg_cli.note_previews.search.sh <search_string> [fuzziness_level] [max_results] [truncation_length]

main() {
  if [ -z "$1" ]; then
      echo "Error: Search string is required" >&2
      echo "Usage: $0 <search_string> [fuzziness_level] [max_results] [truncation_length]" >&2
      echo "  search_string: The text to search for (required)" >&2
      echo "  fuzziness_level: 0-2, default: 0" >&2
      echo "  max_results: Maximum number of results, default: 20" >&2
      echo "  truncation_length: Max note name length, default: 80" >&2
      exit 1
  fi

  local SEARCH_STRING="$1"
  local FUZZINESS_LEVEL="${2:-0}"
  local MAX_RESULT_COUNT="${3:-20}"
  local TRUNCATION_LENGTH="${4:-80}"

  local json=$(jq -nc \
    --arg search "$SEARCH_STRING" \
    --arg fuzz "$FUZZINESS_LEVEL" \
    --arg max "$MAX_RESULT_COUNT" \
    --arg trunc "$TRUNCATION_LENGTH" \
    '{
      searchString: $search,
      fuzzinessLevel: ($fuzz | tonumber),
      maxResultCount: ($max | tonumber),
      noteNameTruncationMaxLength: ($trunc | tonumber)
    }')

  curl --request POST \
      http://localhost:${THORG_SERVER_PORT:?}/note-previews/get/by-search \
      --header "Content-Type: application/json" \
      --silent \
      --data "$json"
}

main "${@}"