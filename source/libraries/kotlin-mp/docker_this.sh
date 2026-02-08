#!/usr/bin/env bash

main() {
  cdi "${THORG_ROOT:?}"/.devcontainer

  ./docker-standup.sh "${@}"
}

main "${@}" || exit 1
