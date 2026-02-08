# Wrapper in charge of installation of SDK man if its missing.
sdkman_wrapper(){
  SDKMAN_INIT_FILE=$HOME/.sdkman/bin/sdkman-init.sh

  if [[ ! -f "${SDKMAN_INIT_FILE}" ]]
  then
    echo.yellow "SDKMAN does not exist installing..."
    curl -s "https://get.sdkman.io" | bash
  fi
  [[ -f "${SDKMAN_INIT_FILE}" ]] || throw "[${SDKMAN_INIT_FILE}] not found after install."

  if ! type sdk &> /dev/null; then
    include ${SDKMAN_INIT_FILE}
  fi

  if ! type sdk &> /dev/null; then
    throw "[sdk] command is missing after including ${SDKMAN_INIT_FILE}"
  fi

  eai2 sdk "${@}"
}
export -f sdkman_wrapper