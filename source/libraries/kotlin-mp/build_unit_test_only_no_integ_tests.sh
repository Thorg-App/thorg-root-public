main() {
  ei2 asgard.env.disable_all_integ_test_env_variables

  ./build.sh
}

main "${@}" || exit 1
