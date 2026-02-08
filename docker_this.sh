#!/usr/bin/env bash
# __enable_bash_strict_mode__

main() {
  cdi "${THORG_ROOT:?}"
  eai2 ./docker.standup-dev-container.sh "${@}"
}

main "${@}"
