# if build.should_skip tests is true, then you should configure your library
# to skip unit tests while running builds.
#
# Example usage:
# asgard.build.should_skip_tests || {
#    echo "Running tests..."
# }
asgard.build.should_skip_tests() {
  if [[ -n "$SHOULD_SKIP_TESTS" ]] && [[ "$SHOULD_SKIP_TESTS" == "${TRUE_STR:?}" ]]; then
    echo.yellow "Expect to skip unit tests because SHOULD_SKIP_TESTS is set to $SHOULD_SKIP_TESTS"
    return "${TRUE:?}"
  else
    return "${FALSE:?}"
  fi
}
export -f asgard.build.should_skip_tests

# To toggle asgard.build.should_skip_tests, run:
asgard.build.config.test_enable() {
  export SHOULD_SKIP_TESTS="${FALSE_STR:?}"
}
export -f asgard.build.config.test_enable

asgard.build.config.test_disable() {
  export SHOULD_SKIP_TESTS="${TRUE_STR:?}"
}
export -f asgard.build.config.test_disable

asgard.build.should_parallelize_build() {
  if [[ -n "$THORG_IS_BUILD_PARALLELIZED" ]] && [[ "$THORG_IS_BUILD_PARALLELIZED" == "${TRUE_STR:?}" ]]; then
    echo.yellow "Expect to parallelize build because THORG_PARALLELIZE_BUILD is set to '$THORG_IS_BUILD_PARALLELIZED'"
    return "${TRUE:?}"
  else
    return "${FALSE:?}"
  fi
}
export -f asgard.build.should_parallelize_build

# To toggle asgard.build.should_parallelize_build, run:
asgard.build.config.parallelize_build_enable() {
  _asgard.set_env_variable_to_true_string_as_enable THORG_IS_BUILD_PARALLELIZED
}
export -f asgard.build.config.parallelize_build_enable

asgard.build.config.parallelize_build_disable() {
  _asgard.set_env_variable_to_false_string_as_disable THORG_IS_BUILD_PARALLELIZED
}
export -f asgard.build.config.parallelize_build_disable

# To toggle iOS in kotlin-mp build:
# [ASGARD_IS_IOS_INCLUDED](thorg://notes/omot9jwqa7ocb2bf2hr3d44/)
asgard.build.config.ios_enable() {
  _asgard.set_env_variable_to_true_string_as_enable ASGARD_IS_IOS_INCLUDED
}
export -f asgard.build.config.ios_enable

asgard.build.config.ios_disable() {
  _asgard.set_env_variable_to_false_string_as_disable ASGARD_IS_IOS_INCLUDED
}
export -f asgard.build.config.ios_disable
