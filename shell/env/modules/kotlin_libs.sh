# 'this_lib' implies that the function should be ran from individual kotlin
# lib directory such as running from
#
# $THORG_ROOT/source/libraries/kotlin-mp/asgardCore

thorg.kotlin.build_this_lib(){
  thorg.kotlin.run_gradlew_command_on_this_lib build
}
export -f thorg.kotlin.build_this_lib

thorg.kotlin.run_gradlew_command_on_this_lib() {
  echo.func "${@}"

  local gradle_cmd="${1:?gradle_cmd Eg: build}"

  # We have captured the gradle_cmd and we will want to pass pass
  # all additional arguments to gradle separately. Hence, we shift
  # gradle_cmd out of arguments structure.
  shift

  local startDir="${PWD:?}"

  local libName
  libName=$(basename "${startDir}")

  cd "$THORG_ROOT/source/libraries/kotlin-mp" || {
    throw "Failed to cd to $THORG_ROOT/source/libraries/kotlin-mp"
  }

  echo.log "libName=${libName}"

  # -z: returns true when value is empty.
  if [[ -z "${*}" ]]; then
    eai2 ./gradlew "${libName}:${gradle_cmd:?}"
  else
    eai2 ./gradlew "${libName}:${gradle_cmd:?}" "${*}"
  fi


  cd "${startDir}" || {
    throw "Failed to cd back to ${startDir}"
  }
}
export -f thorg.kotlin.run_gradlew_command_on_this_lib

# shellcheck disable=SC2155
_thorg.kotlin.run_kotlinmp_script_on_this_lib(){
  local script_name="${1:?First argument should be the script name.}"

  local startDir="$(pwd)"
  local libName=$(basename "${startDir}")

  cd "$THORG_ROOT/source/libraries/kotlin-mp" || {
    throw "Failed to cd to $THORG_ROOT/source/libraries/kotlin-mp"
  }

  [[ -f "${script_name}" ]] || {
  	throw "File ${script_name} does NOT exists."
  }

  echo.green "Running './${script_name}' for libName=${libName}"
  "./${script_name:?}" "${libName}" || {
    throw "Failed to run './${script_name}' for libName=${libName}"
  }

  cd "${startDir}" || {
    throw "Failed to cd back to ${startDir}"
  }
}
export -f _thorg.kotlin.run_kotlinmp_script_on_this_lib

thorg.kotlin.compile_this_lib(){
  _thorg.kotlin.run_kotlinmp_script_on_this_lib single_compile.sh
}
export -f thorg.kotlin.compile_this_lib

thorg.kotlin.clean_this_lib(){
  _thorg.kotlin.run_kotlinmp_script_on_this_lib single_clean.sh
}
export -f thorg.kotlin.clean_this_lib

thorg.kotlin.run_coverage_on_this_lib(){
  _thorg.kotlin.run_kotlinmp_script_on_this_lib single_coverage.sh
}
export -f thorg.kotlin.run_coverage_on_this_lib

thorg.kotlin.run_test_on_this_lib() {
  local startDir="$(pwd)"

  local libName=$(basename "${startDir}")

  cd "$THORG_ROOT/source/libraries/kotlin-mp"

  if [[ -z $1 ]]; then
    numIterations=1
  else
    numIterations=$1
  fi

  for i in $(seq 1 $numIterations); do
    ./single_test.sh "$libName" "$1"
    if [[ "$?" -ne 0 ]]; then
      echo.red "Tests failed for: ${libName}. Aborting (not running further iterations)"
      cd "${startDir}"
      return 1;
    fi
  done

  cd "${startDir}"
}
export -f thorg.kotlin.run_test_on_this_lib
