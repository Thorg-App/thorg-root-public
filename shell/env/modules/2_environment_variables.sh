th.check-for-env-variables-without-aborting(){
  if [[ -z "${THORG_VAULT:-}" ]]; then
    echo.yellow "THORG_VAULT is not defined. Please define it in your ~/.bashrc to point to your thorg-vault repo (within your main dendron note workspace)."
  fi
}
export -f th.check-for-env-variables-without-aborting

th.check-for-required-env-variables-with-interrupt-and-set-additional(){
  # -z: returns true when value is empty.
  if [[ -z "${THORG_ROOT}" ]]; then
    throw "THORG_ROOT is not defined. Please define it in your ~/.bashrc to point to your thorg-root."
  fi

  export THORG_SOURCE_DIR="${THORG_ROOT:?}/source"
  export THORG_KOTLIN_MP_ROOT="${THORG_SOURCE_DIR:?}/libraries/kotlin-mp"
  export THORG_KOTLIN_JVM_ROOT="${THORG_KOTLIN_MP_ROOT}/kotlin-jvm"
  export THORG_VSCODE_ROOT="${THORG_SOURCE_DIR:?}/app/thorg-vscode"
  export THORG_VSCODE_SCRIPT_DIR="${THORG_VSCODE_ROOT}/scripts"
  export THORG_VSCODE_SCRIPT_DEBUG_DIR="${THORG_VSCODE_SCRIPT_DIR}/debug"

  export THORG_ROOT_DEEP_MEMORY="${THORG_ROOT:?}/ai_input/memory/deep"
  export THORG_VSCODE_ROOT_DEEP_MEMORY="${THORG_VSCODE_ROOT:?}/ai_input/memory/deep"

  # [THORG_NODE_VERSION](thorg://notes/pcwxf6bfqqja9guve0seibk)
  #
  # @AnchorPoint("anchor_point.EmWnuzN6YpmyaiS7loJ6NrKv")
  #
  # The value is moved to the file to allow reading of version during setup
  # of Docker container, to be able to install desired container prior to source
  # of thorg.
  export THORG_NODE_VERSION="$(cat "${THORG_ROOT:?}"/_versions/THORG_NODE_VERSION)"

  # [THORG_ROOT_OUT](thorg://notes/yay4wjbnepk1m0iivi9flhs)
  export THORG_ROOT_OUT="${THORG_ROOT:?}/.out"

  export THORG_RELEASES="${THORG_ROOT_OUT:?}/releases"

  # [Thorg Submodule Test Data](thorg://notes/tzlq9q5u5ve1ndzctyjg7do)
  export THORG_TEST_DATA="${THORG_ROOT}/submodules/thorg-submodule-test-data"

  export THORG_SERVER="${THORG_KOTLIN_JVM_ROOT:?}/thorgServer"
  # Note, don't confuse this with thorg server uber jar
  # ([thorg server uber jar](http://www.glassthought.com/notes/hyo6qhk78nvf3pcrcehc275))
  export THORG_DEV_CLI_UBER_JAR="${THORG_KOTLIN_JVM_ROOT:?}/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar"

  # Set the ports in environment to be default values, so that when we start
  # thorg-server in intellij it starts on default port unless we override it.
  #
  # [Default Thorg server port: 7567](thorg://notes/dug20uvoey7v436pjrjj43n)
  export THORG_SERVER_PORT=7567

  # TODO: See if we can remove this environment variable in favor of configuration.
  export THORG_DEFAULT_FALLBACK_PORT=7567

  # -z: returns true when value is empty.
  # TODO: Remove this environment variable in favor of configuration.
  if [[ -z "${THORG_SERVER_MAX_RESULT_COUNT:-}" ]]; then
    export THORG_SERVER_MAX_RESULT_COUNT=1000
  fi

  # [JENKINS_BUILD_BOX_THORG_ROOT](thorg://notes/mcje6hxp1a7xu3yvtw2kb9e)
  #
  # The username is hardcoded on purpose as build box is going to have this username.
  export JENKINS_BUILD_BOX_THORG_ROOT="/Users/nickolaykondratyev/.jenkins/workspace/thorg-ci"

  if [[ -z "${CODE_ROOT_DIR:-}" ]]; then
    # CODE_ROOT_DIR is used in thorg-server as fallback value of where to
    # search for code files. At the time of addition this is used to power
    # the [Anchor Point](thorg://notes/2qsy1nd578d1e9np9wmptxe)
    # functionality.
    export CODE_ROOT_DIR="${THORG_ROOT:?}"
  fi

  # ---------------------------------------------------------------------------------
  # Environment variables that are known by code outside of thorg owned code:

  # Set this to 0 by default so that when we run tests in thorg-server (Eg. from IntelliJ)
  # We will request an open port from the OS. Scripts that start thorg-server
  # for longer running are expected to set this to a specific port (As of now
  # those scripts will use THORG_SERVER_PORT env variable).
  export MICRONAUT_SERVER_PORT=0

  # ## [JAVA_TOOL_OPTIONS](thorg://notes/xg67y57w88rklr2tpwqeifi)/ap.xg67y57w88r
  # When this environment variable is set, the JNI_CreateJavaVM function (in the JNI Invocation API)
  # prepends the value of the environment variable to the options supplied in its JavaVMInitArgs argument.
  #
  # ### We use JAVA_TOOL_OPTIONS to set:
  # - [kotlinx.coroutines.debug (System Property)](thorg://notes/igivoe25sgcu2wifakjn267)/ap.igivoe25sgc
  export JAVA_TOOL_OPTIONS="-Dkotlinx.coroutines.debug"

  if is_in_docker; then
    export KARMA_USE_DOCKER_CHROME=true
  fi
}
export -f th.check-for-required-env-variables-with-interrupt-and-set-additional

main() {
  th.check-for-env-variables-without-aborting

  th.check-for-required-env-variables-with-interrupt-and-set-additional
}
main



