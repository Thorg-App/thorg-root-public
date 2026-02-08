export THORG_KOTLIN_MP_SINGLE_TEST_OUTPUT_FILE="/tmp/thorg_kotlin_mp_single_test_output.txt"

# This function aims to execute command like:
# ```
# ./gradlew singleTest -PtestClass="com.thorg.core.index.impl.IndexSearcherImplTest"
# ```
#
# To allow running a single test class from command line.
#
# Doc note: [singleTest](thorg://notes/xqpk6y1qwyh2k25d1j0gdrs)
_thorg_dev.kotlin_mp.run_single_test(){
  echo.func "${@}"
  echo.log "PWD: ${PWD:?}"

  # Print out for cursor (Refer to ${THORG_CURSOR_RULES:?}/thorg_how_to_test.kt_common.mdc)
  echo "For cursor the following command can be provided:"
  echo.bold '```sh'
  echo.bold "bash -l -c \"_thorg_dev.kotlin_mp.run_single_test ${*}\""
  echo.bold '```'
  # End print out


  install_if_missing realpath

  local testClassOrPath="${1:?testClassOrPath eg-class: com.thorg.core.index.impl.IndexSearcherImplTest. Or full path to test class refer to [singleTest](thorg://notes/xqpk6y1qwyh2k25d1j0gdrs) for more info.}"

  # We will check if the file exists to check if its a path to the test class
  # containing file.
  if [[ -f "${testClassOrPath:?}" || "${testClassOrPath:?}" == */* ]]; then
    local filePath="${testClassOrPath:?}"

    [[ -f "${filePath:?}" ]] || throw "File was not found at [${filePath:?}], maybe you need to pull latest?"

    # We will get the full class name from the file path.
    testClass=$(kt.get_full_class_name "${filePath:?}")

    # Now we will also be able to make it easier and cd to the appropriate
    # directory to be able to run the test class.
    fullPath=$(realpath "${filePath:?}")

    # Change directory to the library containing the test class, so that we can run it
    # even if we were in a different directory to start out with
    eai2 cd "$(file_path.get_one_level_down_directory "${fullPath:?}" "${THORG_KOTLIN_MP_ROOT:?}")"
  else
    echo.log "Did not find file deeming as test class. path=[$testClassOrPath]"
    if [[ "${testClassOrPath:?}" == */* ]]; then
      throw "We were about to deem testClassOrPath=[$testClassOrPath] as test class. However, it contains '/'. Hence, it actually must be a path."
    fi

    testClass="${testClassOrPath:?}"
  fi

  echo.log "Will save output to ${THORG_KOTLIN_MP_SINGLE_TEST_OUTPUT_FILE:?}, you can use 'thorg_dev.kotlin_mp.run_single_test.cat_output' command to cat output."

  # This is to make sure exit code is propagated out of () subshell.
  local temp_exit_code_file
  temp_exit_code_file=$(make_tmp_file)

  # (ASGARD_RUN_INTEG_TESTS="${TRUE_STR:?}" ...) ensures that if its an integ test it will
  # run and not be skipped. Putting this in parenthesis ensures that the variable is only
  # set for this command and not for the entire shell session.
  # Refer to: [Parenthesis Spawn a Subshell](http://www.glassthought.com/notes/yosnjiouxcyenwu8sdbiqy4)
  #
  # Important to note that singleTest in kotlin-mp has 'outputs.upToDateWhen{false}' which
  # makes sure the test runs every time.
  (
    # [ASGARD_IS_RUNNING_AS_SINGLE_TEST](thorg://notes/7yczws2fqj9noc1sht8mflr)
    export ASGARD_IS_RUNNING_AS_SINGLE_TEST=true

    # [ASGARD_TEST_CONSOLE_OUTPUT_ENABLED](thorg://notes/4r65w5u4fo9yplqfbshdwtp)
    export ASGARD_TEST_CONSOLE_OUTPUT_ENABLED=true
    asgard.env.enable_all_integ_test_env_variables

    cdi ${THORG_KOTLIN_MP_ROOT:?}

    # singleJvmTestAuto will auto find the appropriate jvm target to run the test with.
    ea2 ./gradlew singleJvmTestAuto -PtestClass="${testClass:?}"

    echo $? > "$temp_exit_code_file"
  ) 2>&1 | tee "${THORG_KOTLIN_MP_SINGLE_TEST_OUTPUT_FILE:?}"

 # Read the exit code from the file
  local exit_code
  exit_code=$(<"$temp_exit_code_file")

  # Clean up the temporary file
  rm -f "$temp_exit_code_file"

  # Return the exit code
  return "$exit_code"
}
export -f _thorg_dev.kotlin_mp.run_single_test

thorg_dev.kotlin_mp.run_single_test(){
  _thorg_dev.kotlin_mp.run_single_test "${@}"
}
export -f thorg_dev.kotlin_mp.run_single_test


# Cat output file of the last run single test run.
thorg_dev.kotlin_mp.run_single_test.cat_output(){
  cat "${THORG_KOTLIN_MP_SINGLE_TEST_OUTPUT_FILE:?}"
}
export -f thorg_dev.kotlin_mp.run_single_test.cat_output
