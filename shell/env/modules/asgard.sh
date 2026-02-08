# Define newline-delimited string of Asgard test flag environment variables
# Each variable is added with its own inline documentation
#
# ASGARD_RUN_INTEG_TESTS - Run integration tests
# Link: thorg://notes/w9svsx1xmk0qvh00vkxg17w
ASGARD_TEST_FLAG_ENV_VARS="ASGARD_RUN_INTEG_TESTS"
#
# ASGARD_RUN_LOAD_INTEG_TESTS - Run load integration tests
# Link: thorg://notes/33ft1yd8zqdit7u18w1nw3m
ASGARD_TEST_FLAG_ENV_VARS+=$'\n'"ASGARD_RUN_LOAD_INTEG_TESTS"
#
# ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS - Run local Git server integration tests
# Link: thorg://notes/tnby4to6v3htbfjogjlsc8o
ASGARD_TEST_FLAG_ENV_VARS+=$'\n'"ASGARD_RUN_LOCAL_GIT_SERVER_INTEG_TESTS"
#
# ASGARD_RUN_ENDURANCE_TESTS - Run endurance tests
# Link: thorg://notes/0o27iktwc691dkp5kcmoz8c
ASGARD_TEST_FLAG_ENV_VARS+=$'\n'"ASGARD_RUN_ENDURANCE_TESTS"
#
# ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS - Run percentile load integration tests
# Link: thorg://notes/1pjutwbhgszphxgnkxjisv7
ASGARD_TEST_FLAG_ENV_VARS+=$'\n'"ASGARD_RUN_PERCENTILE_LOAD_INTEG_TESTS"
export ASGARD_TEST_FLAG_ENV_VARS



_asgard.set_env_variable_to_true_string_as_enable() {
  local var_name="${1:?}"

  echo.log "${EMOJI_ON:?} ${var_name}=${TRUE_STR:?}"
  export "${var_name}=${TRUE_STR}"
}
export -f _asgard.set_env_variable_to_true_string_as_enable

_asgard.set_env_variable_to_false_string_as_disable() {
  local var_name="${1:?}"

  echo.log "${EMOJI_OFF:?} ${var_name}=${FALSE_STR:?}"
  export "${var_name}=${FALSE_STR}"
}
export -f _asgard.set_env_variable_to_false_string_as_disable

asgard.env.enable_all_integ_test_env_variables(){
  ei2 asgard_test_flags.turn_on_enable_all
}
export -f asgard.env.enable_all_integ_test_env_variables

# Disable all integration tests environment variables.
# [Integration test environment variables.](thorg://notes/gu4y0kpaptixh3i3txc4icn)
asgard.env.disable_all_integ_test_env_variables(){
  ei2 asgard_test_flags.turn_off_disable_all
}
export -f asgard.env.disable_all_integ_test_env_variables

# Sets all environment variables listed in ASGARD_TEST_FLAG_ENV_VARS to 'false' and exports them.
asgard_test_flags.turn_off_disable_all() {
  echo.func "${@}" # Log function entry as per style guide

  echo.log "Disabling all Asgard test flags from ASGARD_TEST_FLAG_ENV_VARS..."

  local var_name # Declare local variable

  # Loop through each line in the newline-delimited string
  while IFS= read -r var_name; do
    # Skip if variable name is empty
    [[ -z "${var_name}" ]] && continue

    # Call the helper function to set the variable to false
    ei2 _asgard.set_env_variable_to_false_string_as_disable "${var_name}"
  done <<< "${ASGARD_TEST_FLAG_ENV_VARS}"

  echo.log "All specified Asgard test flags from ASGARD_TEST_FLAG_ENV_VARS have been set to '${FALSE_STR:-false}'."
}
export -f asgard_test_flags.turn_off_disable_all

asgard_test_flags.turn_on_enable_all() {
  echo.func "${@}" # Log function entry as per style guide

  echo.log "Enabling all Asgard test flags from ASGARD_TEST_FLAG_ENV_VARS..."

  local var_name var_count # Declare local variables

  # Sanity check: ensure we have at least 5 variables
  var_count=$(echo "${ASGARD_TEST_FLAG_ENV_VARS}" | grep -c '^ASGARD_')
  if [[ "${var_count}" -lt 5 ]]; then
    throw "Sanity check failed: ASGARD_TEST_FLAG_ENV_VARS must contain at least 5 variables, but only has ${var_count}."
  fi

  # Loop through each line in the newline-delimited string
  while IFS= read -r var_name; do
    # Skip if variable name is empty
    [[ -z "${var_name}" ]] && continue

    # Call the helper function to set the variable to true
    ei2 _asgard.set_env_variable_to_true_string_as_enable "${var_name}"
  done <<< "${ASGARD_TEST_FLAG_ENV_VARS}"

  echo.log "All specified Asgard test flags from ASGARD_TEST_FLAG_ENV_VARS have been set to '${TRUE_STR:-true}'."
}
export -f asgard_test_flags.turn_on_enable_all