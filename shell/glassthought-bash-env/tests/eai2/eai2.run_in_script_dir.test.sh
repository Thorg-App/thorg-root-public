#!/usr/bin/env bash

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Use a proper test directory that allows execution
# (mktemp may default to a noexec mount like /dev/shm)
__TEST_TMP_DIR="${GT_BASH_ENV:?}/.tmp/eai2_tests_$$"
mkdir -p "${__TEST_TMP_DIR:?}"

# Helper function: prints current directory to stdout
__test_func__print_pwd(){
  echo "${PWD}"
}

# Helper function: returns success
__test_func__success(){
  return 0
}

# Helper function: returns failure
__test_func__failure(){
  return 1
}

# Cleanup function to remove test temp directory
__cleanup_test_tmp_dir(){
  rm -rf "${__TEST_TMP_DIR:?}" 2>/dev/null || true
}

# bashunit tear_down_suite - called after all tests complete
tear_down_suite(){
  __cleanup_test_tmp_dir
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir flag with a valid script
# WHEN: eai2 executes the script
# THEN: execution happens in the script's directory
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__executes_in_script_directory(){
  # GIVEN
  local test_script="${__TEST_TMP_DIR:?}/test_exec_in_dir.sh"
  cat > "${test_script}" << 'EOF'
#!/usr/bin/env bash
echo "${PWD}"
EOF
  chmod +x "${test_script}"

  local expected_dir
  expected_dir="$(dirname "$(realpath "${test_script}")")"

  # WHEN
  local actual_dir
  actual_dir="$(eai2 --run-in-script-dir "${test_script}" 2>/dev/null)"

  # THEN
  assert_equals "${expected_dir}" "${actual_dir}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir flag with a valid script
# WHEN: eai2 executes successfully
# THEN: returns to original directory after execution
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__returns_to_original_dir_on_success(){
  # GIVEN
  local starting_dir="${PWD}"
  local test_script="${__TEST_TMP_DIR:?}/test_return_dir.sh"
  cat > "${test_script}" << 'EOF'
#!/usr/bin/env bash
echo "executed"
EOF
  chmod +x "${test_script}"

  # WHEN
  eai2 --run-in-script-dir "${test_script}" 2>/dev/null

  # THEN
  assert_equals "${starting_dir}" "${PWD}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir flag with a script that fails
# WHEN: eai2 executes and the script returns non-zero
# THEN: eai2 throws/exits with error (no return to original dir because process exits)
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__throws_on_script_failure(){
  # Disable errexit for this test (we expect failure)
  set +e

  # GIVEN
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local test_script="${__TEST_TMP_DIR:?}/test_fail_script.sh"
  cat > "${test_script}" << 'EOF'
#!/usr/bin/env bash
exit 1
EOF
  chmod +x "${test_script}"

  # WHEN - run in subshell to capture exit code
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2 --run-in-script-dir "${test_script}" 2>/dev/null
  )
  exit_code=$?

  # Restore original mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # THEN - should exit with error code (throw behavior)
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir flag with a non-existent file
# WHEN: eai2 is called
# THEN: throws an error
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__throws_when_script_does_not_exist(){
  # Disable errexit for this test (we expect failure)
  set +e

  # GIVEN
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  local non_existent_file="/tmp/this_file_does_not_exist_$$.sh"

  # WHEN - run in subshell to capture exit code
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2 --run-in-script-dir "${non_existent_file}" 2>/dev/null
  )
  exit_code=$?

  # Restore original mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # THEN
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir flag without any script argument
# WHEN: eai2 is called
# THEN: throws an error (empty script)
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__throws_when_script_is_empty(){
  # Disable errexit for this test (we expect failure)
  set +e

  # GIVEN
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  # WHEN - run in subshell to capture exit code
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2 --run-in-script-dir "" 2>/dev/null
  )
  exit_code=$?

  # Restore original mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # THEN
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# -----------------------------------------------------------------------------
# GIVEN: no --run-in-script-dir flag
# WHEN: eai2 executes a command
# THEN: stays in current directory (original behavior unchanged)
# -----------------------------------------------------------------------------

test__eai2__without_flag__stays_in_current_directory(){
  # GIVEN
  local starting_dir="${PWD}"

  # WHEN
  eai2 __test_func__print_pwd 2>/dev/null

  # THEN
  assert_equals "${starting_dir}" "${PWD}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir with a script in a subdirectory
# WHEN: eai2 executes the script
# THEN: correctly resolves and executes in the subdirectory
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__works_with_subdirectory(){
  # GIVEN
  local test_subdir="${__TEST_TMP_DIR:?}/subdir"
  mkdir -p "${test_subdir}"
  local test_script="${test_subdir}/test_script.sh"
  cat > "${test_script}" << 'EOF'
#!/usr/bin/env bash
echo "${PWD}"
EOF
  chmod +x "${test_script}"

  local expected_dir
  expected_dir="$(dirname "$(realpath "${test_script}")")"

  # WHEN
  local actual_dir
  actual_dir="$(eai2 --run-in-script-dir "${test_script}" 2>/dev/null)"

  # THEN
  assert_equals "${expected_dir}" "${actual_dir}"
}

# -----------------------------------------------------------------------------
# GIVEN: --run-in-script-dir with a relative path to a script
# WHEN: eai2 executes the script
# THEN: correctly resolves the relative path and executes in script directory
# -----------------------------------------------------------------------------

test__eai2__run_in_script_dir__works_with_relative_path(){
  # GIVEN
  local test_subdir="${__TEST_TMP_DIR:?}/rel_path_test"
  mkdir -p "${test_subdir}"
  local test_script="${test_subdir}/test_script.sh"
  cat > "${test_script}" << 'EOF'
#!/usr/bin/env bash
echo "${PWD}"
EOF
  chmod +x "${test_script}"

  local expected_dir
  expected_dir="$(realpath "${test_subdir}")"

  # Create relative path from parent directory
  local original_dir="${PWD}"
  cd "$(dirname "${test_subdir}")" || return 1
  local relative_path="./$(basename "${test_subdir}")/test_script.sh"

  # WHEN
  local actual_dir
  actual_dir="$(eai2 --run-in-script-dir "${relative_path}" 2>/dev/null)"

  # THEN
  assert_equals "${expected_dir}" "${actual_dir}"

  # Return to original directory
  cd "${original_dir}" || return 1
}

# -----------------------------------------------------------------------------
# GIVEN: unknown flag passed to eai2
# WHEN: eai2 is called
# THEN: throws an error for unknown flag
# -----------------------------------------------------------------------------

test__eai2__throws_on_unknown_flag(){
  # Disable errexit for this test (we expect failure)
  set +e

  # GIVEN
  local original_interrupt_mode="${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY:-${FALSE}}"
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE}"

  # WHEN - run in subshell to capture exit code
  local exit_code
  (
    export GT_ERROR_LOG_FILE=""
    eai2 --unknown-flag echo hello 2>/dev/null
  )
  exit_code=$?

  # Restore original mode
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${original_interrupt_mode}"

  # THEN
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}
