#!/usr/bin/env bash

# Runs thorg server using $THORG_ROOT/dendron_notes as workspace.
#
# Primary use-case is running thorg server in docker to allow claude
# code to have access to thorg vault.
main() {
  mkdir -p "./.tmp"
  local tmp_config_file="./.tmp/config_file_for_running_thorg_vault_from_thorg_root.json"

  eai2 _templatize_relaxed_shell_syntax ${THORG_SERVER:?}/data/template/ThorgBackendConfig/ThorgBackendConfig.template.json > "${tmp_config_file:?}"

  ./run.sh "${tmp_config_file:?}"
}

main "${@}"
