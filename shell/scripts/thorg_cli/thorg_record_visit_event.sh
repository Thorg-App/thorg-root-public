#!/usr/bin/env bash
__enable_bash_strict_mode__

# Send visitation event to a note, using current timestamp as timestampMillisSinceEpoch
#
# Related:
# - [Visit Event](thorg://notes/mtqlxekydd6foim6fmoxnd5)
# - [Visit History](thorg://notes/8ibs0piy6rnlh33tewcgoby)
main() {
  local action="${1:-FOCUS}"
  local note_path="${2:-/Users/nkondrat/dendron_ws/personal/hi1.md}"
  local timestamp=$(date +%s%3N)

  if [ "$action" != "FOCUS" ] && [ "$action" != "UNFOCUS" ]; then
    throw "Invalid action: [$action]. Must be either [FOCUS] or [UNFOCUS]"
  fi

  eai2 curl -X POST -H "Content-Type: application/json" \
    -d "{\"notePath\":\"$note_path\",\"action\":\"${action:?}\",\"timestampMillisSinceEpoch\":$timestamp}" \
    "http://localhost:$THORG_SERVER_PORT/visit-history/enqueue-event/by-note-path"
}

main "${@}"