_thorg_dev.kotlin_wrapper_run() {
  echo.func "${@}"

  [ -z "${THORG_ROOT:-}" ] && throw "THORG_ROOT environment variable is not set"
  [ -z "${THORG_DEV_CLI_UBER_JAR:-}" ] && throw "THORG_DEV_CLI_UBER_JAR environment variable is not set"

  local kotlin_main_class="${1:?kotlin main class is required}"
  shift

  # If the JAR doesn't exist, build it
  if [ ! -f "${THORG_DEV_CLI_UBER_JAR}" ]; then
    echo.log "Uber JAR not found at ${THORG_DEV_CLI_UBER_JAR}, building it now..."

    # Navigate to the thorgDevCli directory
    cd "${THORG_KOTLIN_JVM_ROOT:?}/thorgDevCli" || throw "Failed to navigate to thorgDevCli directory"

    # Build the project
    ./gradlew build >&2 || throw "Failed to build thorgDevCli project"

    # Verify the JAR was created
    [ ! -f "${THORG_DEV_CLI_UBER_JAR}" ] && throw "Failed to create uber JAR at ${THORG_DEV_CLI_UBER_JAR}"
  fi

  # Execute the Kotlin main class
  #
  # Not throwing here to allow the caller to receive return code and act accordingly.
  java -cp "${THORG_DEV_CLI_UBER_JAR}" "${kotlin_main_class}" "$@"
}
export -f _thorg_dev.kotlin_wrapper_run
