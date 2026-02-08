# Refer to ${GT_BASH_ENV}/tests/sample.test.sh for an example of a bash unit test.
gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env(){
  # Use 'sh' to not perform custom file filtering.
  gt.bash_env.unit_test.recursively_find_bash_unit_tests_and_run_them "${GT_BASH_ENV}" sh || {
    throw "Bash unit tests did not pass, look at the output above."
  }
}
export -f gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env
