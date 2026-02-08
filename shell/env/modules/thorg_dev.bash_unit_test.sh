thorg_dev.bash_unit_test.run_all_bash_unit_tests(){
  # Use 'sh' to not perform custom file filtering.
  gt.bash_env.unit_test.recursively_find_bash_unit_tests_and_run_them "${THORG_ROOT:?}/shell" sh || {
    throw "Bash unit tests did not pass, look at the output above."
  }
}
export -f thorg_dev.bash_unit_test.run_all_bash_unit_tests
