main() {
  # Keep this check using standard bash. Don't use any of our own commands when checking.
  if ! command -v gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env &> /dev/null; then
    echo "command=gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env is missing. Have you successfully sourced glass thought bahs env?"
    exit 1
  fi

  # This will hide the log  errors that are expected to be added by tests from the
  # [gt.throw.validate_no_errors_in_file_and_exit] method that will be
  # called at higher level script. As the unit test errors will go to this log
  # file and not the official error log file.
  export GT_ERROR_LOG_FILE="/tmp/error-file-added-for-gt-tests-$$"

  if gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env; then
    echo "All tests passed!"
  else
    echo "Some tests did NOT pass."
    exit 5
  fi
}

main "${@}" || exit 1
