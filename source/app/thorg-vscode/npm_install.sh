#!/usr/bin/env bash
# __enable_bash_strict_mode__

main() {
  cdi "${THORG_VSCODE_ROOT:?}"

  npm install

  fd package.json ./libs/ \
    | apply dirname \
    | apply_in_directory --announce npm install
}

main "${@}"
