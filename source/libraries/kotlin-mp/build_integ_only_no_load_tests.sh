main() {
  (
    ei2 asgard_test_flags.turn_off_disable_all
    ei2 _asgard.set_env_variable_to_true_string_as_enable ASGARD_RUN_INTEG_TESTS

    ./build.sh
  )
  echo.green "Integration tests build completed successfully."
}

main "${@}" || exit 1
