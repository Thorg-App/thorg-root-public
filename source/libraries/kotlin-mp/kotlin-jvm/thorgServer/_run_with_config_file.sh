#!/usr/bin/env bash

_set_port_if_THORG_SERVER_PORT_specified(){
  # -n: return true when value is not empty.
  if [[ -n "${THORG_SERVER_PORT}" ]]; then
    echo ""
    echo "THORG_SERVER_PORT specified to ${THORG_SERVER_PORT:?}, using it."
    export MICRONAUT_SERVER_PORT="${THORG_SERVER_PORT:?}"
  else
    echo ""
    echo "THORG_SERVER_PORT env variable not specified, will use default THORG_DEFAULT_FALLBACK_PORT=${THORG_DEFAULT_FALLBACK_PORT:?}."
    export MICRONAUT_SERVER_PORT="${THORG_DEFAULT_FALLBACK_PORT:?}"
  fi
}

main() {
  local config_file="${1:?config_file [THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d)}"

  eai2 _set_port_if_THORG_SERVER_PORT_specified

  java.verify_version_is ${THORG_DEFAULT_JAVA_VERSION:?}
  echo.bold "Running thorg server, BASHPID=[$BASHPID], PID=[$$]"

  cdi "${THORG_SERVER:?}"

  # [InputArgs](thorg://notes/4wlykszfqsf4dvq4aibhqfe)
  #
  # @AnchorPoint("anchor_point.rgHE7HM9LvUbLy256LmWnnrI")
  eai2 "${THORG_SERVER:?}"/gradlew run --args="--config-file ${config_file:?}"
}
main "${@}" || exit 1
