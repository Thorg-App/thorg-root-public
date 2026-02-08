#!/usr/bin/env bash

source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_env_source.sh" || {
  echo "❌ Failed to source _jenkins_env_source.sh"
  exit 1
}

# shellcheck disable=SC2120
_setup_percentile_env_variables(){
  echo.func "${@}"

  # Turn off IOS
  ei2 asgard.build.config.ios_disable

  # We just need [ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS](thorg://notes/1pjutwbhgszphxgnkxjisv7)
  # for these tests test.
  ei2 asgard_test_flags.turn_off_disable_all
  ei2 _asgard.set_env_variable_to_true_string_as_enable ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS

  # Sanity check that we haven't excluded slower running tests.
  # [ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS](thorg://notes/1qfr40tk14tnnmtpswrkym2)
  [[ "${ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS}" == "${TRUE:?}" ]] && throw "should not exclude slower running tests"

  # Sanity check that we have percentile tests enabled so we don't just skip them.
  [[ "${ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS}" == "${FALSE:?}" ]] && throw "we must have percentile load tess enabled"

  # Set memory for test JVMs to avoid 512MB default limit
  export GRADLE_OPTS="${GRADLE_OPTS:-} -Xmx1501m"

  thorg.env.print_env_variables
}

_run_core_impl(){
  "${THORG_ROOT:?}"/source/tools/jenkins/pipeline/impl/percentile/percentile_tests_without_multiply_factor.sh
}

main() {
  echo
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting MAIN (jenkins_execute_percentile_tests.sh)..."

  _setup_percentile_env_variables
  _run_core_impl

  source "${THORG_ROOT:?}/source/tools/jenkins/pipeline/_jenkins_source_at_end.sh" || exit 1
}

main "${@}" || exit 1

