#!/usr/bin/env bash

include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh


main() {
  cdi "${OUT_DIR:?}"
  python3 -m http.server 8000
}

main "${@}"
