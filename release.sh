_execute_script_for_release() {
  local script="${1:?script}"

  local start_time=$(now_millis)

  execute_the_script_in_its_dir "${script:?}"

  local end_time=$(now_millis)
  local execution_time_seconds="$(( (end_time - start_time) / 1000 ))"

  echo "{\"script\":\"${script}\",\"execution_time_seconds\":${execution_time_seconds}}" >> "${RELEASE_SCRIPTS_EXECUTION_TIME_MILLIS}"
}

_announce_release_completed(){
    echo ""
    asgard.say "DONE with ./release.sh at THORG_ROOT"

    echo ""
    echo "=== Script Execution Times ==="
    cat "${RELEASE_SCRIPTS_EXECUTION_TIME_MILLIS}"
    echo "=============================="
    echo ""

    echo.green "DONE with ./release.sh at THORG_ROOT"
}

# [${THORG_ROOT}/release.sh](http://localhost:7567/notes/el37lto85jac5o2ia3ymya9)
main() {
  # Create tmp file to track script execution times
  export RELEASE_SCRIPTS_EXECUTION_TIME_MILLIS="${THORG_ROOT:?}/.out/release_execution_times_$(now_millis).txt"
  mkdir -p "$(dirname "${RELEASE_SCRIPTS_EXECUTION_TIME_MILLIS}")"
  touch "${RELEASE_SCRIPTS_EXECUTION_TIME_MILLIS}"

  # Pairs with '_verify_tests_ran.sh' and cleans out test markers.
  # See ${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/README.md for details.
  eai2 "${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/_clean_verifier_data.sh"

  _execute_script_for_release "${THORG_ROOT}/super_clean.sh"

  # Run the thorg-env bash unit tests as part of release process.
  _execute_script_for_release "${THORG_ROOT:?}/shell/env/build.sh"
  # Run the glass thought bash unit tests as part of release process.
  _execute_script_for_release "${GT_BASH_ENV}/release.sh"

  _execute_script_for_release "${THORG_ROOT}/source/libraries/kotlin-mp/release.sh"
  _execute_script_for_release "${THORG_ROOT}/source/app/thorg-vscode/release.sh"

  # Pairs with '_clean_verifier_data.sh' and verifies that test markers for
  # verified projects have been added.
  eai2 "${THORG_ROOT:?}/shell/scripts/tests_ran_verifier/_verify_tests_ran.sh"

  _announce_release_completed
}

main "${@}" || exit 1
