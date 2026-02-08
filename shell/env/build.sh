main() {
  # Run all bash unit tests as part of shell build
  thorg_dev.bash_unit_test.run_all_bash_unit_tests
}

main "${@}" || exit 1
