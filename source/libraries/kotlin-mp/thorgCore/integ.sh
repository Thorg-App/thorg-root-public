main() {
  _asgard.set_env_variable_to_true_string_as_enable ASGARD_RUN_INTEG_TESTS

  ./build.sh
}

main "${@}" || exit 1
