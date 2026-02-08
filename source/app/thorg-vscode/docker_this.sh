#!/usr/bin/env bash

# Stands up docker container.
#
# It will actually stand up container for the THORG_ROOT directory since we
# always want to mount GIT root repo (so that docker knows of git history).
main() {
  cdi "${THORG_ROOT:?}"/.devcontainer

  ./docker-standup.sh "${@}"
}

main "${@}" || exit 1
