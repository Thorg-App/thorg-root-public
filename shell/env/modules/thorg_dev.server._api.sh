__thorg_dev.server.api.get_port(){
  echo "${THORG_SERVER_PORT:?}"
}

__thorg_dev.server.api.call_GET_endpoint(){
  local endpoint_suffix="${1:?endpoint_suffix example=[/dev/dump-thorg-state]}"
  shift
  local other_args="${@}"

  local endpoint="http://localhost:$(__thorg_dev.server.api.get_port)${endpoint_suffix:?}"

  # -z: returns true when value is empty.
  if [[ -z "${other_args}" ]]; then
    curl "${endpoint:?}"
  else
    curl "${endpoint:?}" "${other_args}"
  fi
}
