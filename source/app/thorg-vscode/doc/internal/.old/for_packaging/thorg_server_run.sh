_set_port_if_THORG_SERVER_PORT_specified(){
  # -n: return true when value is not empty.
  if [[ -n "${THORG_SERVER_PORT}" ]]; then
    echo ""
    echo "THORG_SERVER_PORT specified to ${THORG_SERVER_PORT:?}, using it."
    export MICRONAUT_SERVER_PORT="${THORG_SERVER_PORT:?}"
  else
    echo ""
    echo "THORG_SERVER_PORT env variable not specified, will use default 7567."
    export MICRONAUT_SERVER_PORT=7567
  fi
}

verify_java_version() {
    local required_version=17

    # Extract the Java version from the `java -version` command
    local java_version=$(java -version 2>&1 | awk -F[\"_] '/version/ {print $2}' | cut -d'.' -f1)

    # Ensure java_version is not empty
    if [ -z "$java_version" ]; then
        echo "'java' command is not correctly configured, and did tno give a valid version." >&2
        exit 1
    fi

    # Compare the extracted version with the required version
    if [ "$java_version" -lt "$required_version" ]; then
        echo "Java version $java_version is less than the required version $required_version."
        exit 1
    fi
}

main() {
  verify_java_version

  _set_port_if_THORG_SERVER_PORT_specified

  thorg_server_jar=$(ls | grep thorgServer | grep jar)

  java -jar "${thorg_server_jar:?}"
}

main "${@}" || exit 1
