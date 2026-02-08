#!/usr/bin/env bash

main() {
  git clone git@gitlab.com:vintrin/thorg-vault-private.git
  git clone git@github.com:lillianturner/realnotes.git

  echo "CLONED REPOs"
}

main "${@}"
