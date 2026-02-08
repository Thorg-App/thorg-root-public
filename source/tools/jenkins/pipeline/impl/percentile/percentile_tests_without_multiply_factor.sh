main() {
  cdi "${THORG_ROOT:?}"

  # Find all files ending in *Percentile*Test.kt under the source directory.
  find "${THORG_ROOT:?}/source/" -type f -name '*Percentile*Test.kt' -print0 | \
    while IFS= read -r -d $'\0' test_file_path; do
      if [[ -n "${test_file_path}" ]]; then
        echo.log "  🧪 Running percentile test: ${test_file_path}"

        # Execute the test using the 'ei' command wrapper (assuming it handles errors)
        ei2 thorg_dev.kotlin_mp.run_single_test "${test_file_path}"
      fi
  done

  echo.green "--------------------------------------------------------------------------------"
  echo.green "Percentile Tests Succeeded."
  echo.green "With these most relevant/optional environment variables:"
  echo.green "THORG_SLA_LOCAL_PERCENTILE_MULTIPLIER=[${THORG_SLA_LOCAL_PERCENTILE_MULTIPLIER}]"
  echo.green "ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS=[${ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS}]"
}

main "${@}" || exit 1
