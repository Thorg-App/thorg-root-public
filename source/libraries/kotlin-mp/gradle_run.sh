#!/usr/bin/env bash

main() {
  local chosen_path tasks_jsonl
  tasks_jsonl="$(./gradle_tasks_jsonl_cached.sh)"
  chosen_path=$(echo "${tasks_jsonl:?}" | jq .path -r | fzf)

  # -n: return true when value is not empty.
  if [[ -n "${chosen_path}" ]]; then
    if shell.is_command_defined history_add; then
      history_add ./gradle_run.sh
      history_add ./gradlew "${chosen_path:?}"
    fi

    eai2 ./gradlew "${chosen_path:?}"
  fi
}

# Do not [exit 1] here so that this script can be sourced safely.
#
# This sourcing is desired so that we can use history_add function.
main "${@}"
