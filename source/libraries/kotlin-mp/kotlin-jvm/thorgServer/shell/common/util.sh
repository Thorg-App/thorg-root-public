export EXAMPLE_NOTE_NAME="t.m.meetings.rolling-log-next-meeting"

thorg_server.util.format_thorg_server_url(){
  local url_path="${1:?url path to use Example: /thorg/notes/get/all}"

  # -z: returns true when value is empty.
  if [[ -z "${THORG_WORKSPACE_DIR:-}" ]]; then
    throw "[THORG_WORKSPACE_DIR] env variable is not set. Will not be able to find serve port."
  fi

  local port_file=${THORG_WORKSPACE_DIR}/.thorg/tmp/server/instance/server.port
  [[ -f "${port_file:?}" ]] || throw "File was not found at [${port_file:?}] Maybe server is not running?"
  
  local port="$(< "${port_file:?}")"

  echo "http://localhost:${port:?}${url_path:?}"
}

thorg_server.util.curl_get(){
  local url_path="${1:?url path to get with curl Example: /thorg/notes/get/all}"

  url="$(thorg_server.util.format_thorg_server_url "${url_path:?}")"
  echo.dim "> curl ${url:?}" >&2
  curl "${url:?}"
}

thorg_server.util.curl_post.get_notes(){
  thorg_server.util.curl_post "${@}" | jq '.notes[]'
}

thorg_server.util.curl_post(){
  local url_path="${1:?url path to get with curl Example: /thorg/notes/get/all}"
  local data="${2}"

  # -z: returns true when value is empty.
  if [[ -z "${data}" ]]; then
    data="{}"
  fi

  local url="$(thorg_server.util.format_thorg_server_url "${url_path:?}")"

  echo.dim "Posted to ${url:?} with data: ${data:?}" >&2

  echo.dim "CURL REQUEST BEING SENT:" >&2
  echo.dim "curl --request POST ${url:?} --header \"Content-Type: application/json\" --silent --data '${data:?}'" >&2

  curl --request POST "${url:?}" \
       --header "Content-Type: application/json" \
       --silent \
       --data "${data:?}"


  if [[ "${?}" -ne 0 ]]; then
    throw "Failed to post to ${url:?} with data: ${data:?}"
  fi
}
