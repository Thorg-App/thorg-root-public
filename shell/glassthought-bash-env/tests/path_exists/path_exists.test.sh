#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Source the environment to get access to the function under test
source "${GT_BASH_ENV:?}/glassthought-env.sh"

# Setup: Create temporary test directory and files
setup() {
  # Create temporary directory for test files
  TEST_DIR=$(mktemp -d)
  TEST_FILE="${TEST_DIR}/test_file.txt"
  TEST_SUBDIR="${TEST_DIR}/test_subdir"
  TEST_SYMLINK="${TEST_DIR}/test_symlink"
  TEST_NONEXISTENT="${TEST_DIR}/does_not_exist"

  # Create test file
  echo "test content" > "${TEST_FILE}"

  # Create test directory
  mkdir -p "${TEST_SUBDIR}"

  # Create test symlink
  ln -s "${TEST_FILE}" "${TEST_SYMLINK}"
}

# Teardown: Clean up temporary test files
teardown() {
  if [[ -d "${TEST_DIR}" ]]; then
    rm -rf "${TEST_DIR}"
  fi
}

# Test: path_exists returns 0 for an existing file
test__path_exists__existing_file() {
  path_exists "${TEST_FILE}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists returns 0 for an existing directory
test__path_exists__existing_directory() {
  path_exists "${TEST_SUBDIR}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists returns 0 for an existing symlink
test__path_exists__existing_symlink() {
  path_exists "${TEST_SYMLINK}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists returns 1 for a non-existent path
test__path_exists__nonexistent_path() {
  result=$(path_exists "${TEST_NONEXISTENT}"; echo $?)

  assert_equals "1" "${result}"
}

# Test: path_exists throws error when called with no arguments
test__path_exists__no_arguments() {
  local exit_code
  (path_exists 2>/dev/null) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Test: path_exists throws error when called with multiple arguments
test__path_exists__multiple_arguments() {
  local exit_code
  (path_exists "${TEST_FILE}" "${TEST_SUBDIR}" 2>/dev/null) || exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Test: path_exists returns 0 for current directory (.)
test__path_exists__current_directory() {
  path_exists "."
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists returns 0 for parent directory (..)
test__path_exists__parent_directory() {
  path_exists ".."
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists handles paths with spaces
test__path_exists__path_with_spaces() {
  local file_with_spaces="${TEST_DIR}/file with spaces.txt"
  echo "test" > "${file_with_spaces}"

  path_exists "${file_with_spaces}"
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# Test: path_exists handles empty string argument
test__path_exists__empty_string() {
  result=$(path_exists ""; echo $?)

  # Empty string should be treated as non-existent path
  assert_equals "1" "${result}"
}

# Test: path_exists detects broken symlink
test__path_exists__broken_symlink() {
  local broken_symlink="${TEST_DIR}/broken_link"
  # Create symlink to non-existent target
  ln -s "/nonexistent/target/file" "${broken_symlink}"

  # -e returns false for broken symlinks, but -L would return true
  # path_exists uses -e, so broken symlink should return 1
  result=$(path_exists "${broken_symlink}"; echo $?)

  assert_equals "1" "${result}"
}
