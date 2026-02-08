# I presume in the future this script will grow to something like
# Auto committing to release branch upon successful build.
main() {
  eai2 asgard_test_flags.turn_on_enable_all

  # [ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS](thorg://notes/1pjutwbhgszphxgnkxjisv7)
  #
  # ## Why disable
  # We will run percentile tests in a separate jenkins step.
  eai2 _asgard.set_env_variable_to_false_string_as_disable ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS

  # [ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS](thorg://notes/tnby4to6v3htbfjogjlsc8o)
  #
  # ## Why disable
  # We aren't launching with GIT integration. Hence, for now turning off local SSH
  # server tests as they take more setup that is not ROI worth it on build box if
  # we aren't launching with GIT integration.
  eai2 _asgard.set_env_variable_to_false_string_as_disable ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS

  thorg.env.print_env_variables

  # [ASGARD_LIGHT_RELEASE](thorg://notes/yhrvxgcjdxmv21mrgejpryt)
  # @AnchorPoint("anchor_point.5DShLx1MEdSyFhtEEwMMHsYd.E")
  if is_true "${ASGARD_LIGHT_RELEASE}"; then
    if is_under_jenkins; then
      throw "ASGARD_LIGHT_RELEASE is TRUE under Jenkins which is NOT allowed. See [ASGARD_LIGHT_RELEASE](thorg://notes/yhrvxgcjdxmv21mrgejpryt)"
    fi

    eai2 _asgard.set_env_variable_to_false_string_as_disable ASGARD_RUN_LOAD_INTEG_TESTS
    eai2 _asgard.set_env_variable_to_false_string_as_disable ASGARD_RUN_ENDURANCE_TESTS
  else
    # ASGARD_LIGHT_RELEASE != TRUE
    [[ "${ASGARD_RUN_LOAD_INTEG_TESTS:?}" == "true" ]] || throw "ASGARD_RUN_LOAD_INTEG_TESTS is not set true"
    [[ "${ASGARD_RUN_ENDURANCE_TESTS:?}" == "true" ]] || throw "ASGARD_RUN_ENDURANCE_TESTS is not set true"
  fi

  # Sanity check key environment variables
  # [ASGARD_RUN_INTEG_TESTS](thorg://notes/w9svsx1xmk0qvh00vkxg17w)
  # [ASGARD_RUN_LOAD_INTEG_TESTS](thorg://notes/33ft1yd8zqdit7u18w1nw3m)
  # [ASGARD_RUN_ENDURANCE_TESTS](thorg://notes/0o27iktwc691dkp5kcmoz8c)
  [[ "${ASGARD_RUN_INTEG_TESTS:?}" == "true" ]] || throw "ASGARD_RUN_INTEG_TESTS is not set true"

  # Sanity check that we haven't excluded slower running tests.
  # [ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS](thorg://notes/1qfr40tk14tnnmtpswrkym2)
  [[ "${ASGARD_EXCLUDE_SLOWER_RUNNING_TESTS}" == "${TRUE:?}" ]] && throw "should not exclude slower running tests"


  eai2 ./clean.sh
  eai2 ./build.sh
}

main "${@}" || exit 1
