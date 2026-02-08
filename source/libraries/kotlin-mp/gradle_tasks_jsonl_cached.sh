#!/usr/bin/env bash

_gradle_tasks_jsonl() {
  ./gradlew --quiet --console=plain tasksJson | jq .[] -c
}
export -f _gradle_tasks_jsonl

main() {
  memoize_by_pwd _gradle_tasks_jsonl
}

main "${@}" || exit 1
