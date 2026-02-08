#!/usr/bin/env bash

# [thorgServer/run.sh](thorg://notes/6zw48aqtrtuhngzehusq7du)
#
# @AnchorPoint("anchor_point.sXlfMcUlDfXokqU7136vmHNa.E")
main() {
  cdi "${THORG_SERVER:?}"

  if [[ ! -d "${JAVA_HOME:-}" ]]; then
    throw "Directory JAVA_HOME=[${JAVA_HOME:-}] does not exists."
  fi

  # [THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d)
  #
  # @AnchorPoint("anchor_point.9jQGoMyOuPXC4I7zKiNhY3c7")
  if [[ ! -f "${THORG_SERVER_DEV_CONFIG_FILE}" ]]; then
    throw "[THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d) environment variable is not set to a file."
  fi


  ./_run_with_config_file.sh "${THORG_SERVER_DEV_CONFIG_FILE:?}"
}
main "${@}" || exit 1
