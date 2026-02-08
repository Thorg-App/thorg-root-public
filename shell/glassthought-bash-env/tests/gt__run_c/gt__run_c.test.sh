#!/usr/bin/env bash
# Tests for gt__run_c function

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Get the directory of this test file
TEST_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
C_DIR="${TEST_DIR}/c"

# =============================================================================
# BASIC FUNCTIONALITY TESTS
# =============================================================================

test__gt__run_c__return_0_success() {
  local output
  output=$(gt__run_c "${C_DIR}/return_0.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__gt__run_c__return_1_valid() {
  local output
  output=$(gt__run_c "${C_DIR}/return_1.c" 2>&1)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__gt__run_c__return_10_remapped_to_1() {
  # Test that when C program returns 10, gt__run_c remaps it to 1
  local output
  output=$(gt__run_c "${C_DIR}/return_10.c" 2>&1)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__gt__run_c__empty_output_succeeds() {
  local output
  output=$(gt__run_c "${C_DIR}/empty_output.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

# =============================================================================
# OUTPUT TESTS
# =============================================================================

test__gt__run_c__print_hello_world() {
  local output
  output=$(gt__run_c "${C_DIR}/print_hello.c" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "Hello World" "${output}"
}

test__gt__run_c__print_to_stderr() {
  local stderr_output
  stderr_output=$(gt__run_c "${C_DIR}/print_to_stderr.c" 2>&1 >/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "Error message to stderr" "${stderr_output}"
}

test__gt__run_c__print_both_streams() {
  local combined_output
  combined_output=$(gt__run_c "${C_DIR}/print_both_streams.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "stdout message" "${combined_output}"
  assert_matches "stderr message" "${combined_output}"
}

# =============================================================================
# ARGUMENT PASSING TESTS
# =============================================================================

test__gt__run_c__no_args() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_count.c" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "0" "${output}"
}

test__gt__run_c__single_arg() {
  local output
  output=$(gt__run_c "${C_DIR}/echo_args.c" "test_arg" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "test_arg" "${output}"
}

test__gt__run_c__multiple_args() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_count.c" "arg1" "arg2" "arg3" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "3" "${output}"
}

test__gt__run_c__args_with_spaces() {
  local output
  output=$(gt__run_c "${C_DIR}/echo_args.c" "arg with spaces" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "arg with spaces" "${output}"
}

test__gt__run_c__args_with_special_chars() {
  local output
  output=$(gt__run_c "${C_DIR}/special_chars_in_args.c" "test\$var" "test*glob" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "test\\\$var" "${output}"
  assert_matches "test\\*glob" "${output}"
}

test__gt__run_c__arg_with_quotes() {
  local output
  output=$(gt__run_c "${C_DIR}/echo_args.c" "arg'with'quotes" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "arg'with'quotes" "${output}"
}

test__gt__run_c__empty_string_arg() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_count.c" "" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "1" "${output}"
}

test__gt__run_c__many_args() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_count.c" {1..10} 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "10" "${output}"
}

# =============================================================================
# CONDITIONAL RETURN TESTS
# =============================================================================

test__gt__run_c__return_based_on_arg_true() {
  local output
  output=$(gt__run_c "${C_DIR}/return_based_on_arg.c" "true" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__gt__run_c__return_based_on_arg_false() {
  local output
  output=$(gt__run_c "${C_DIR}/return_based_on_arg.c" "false" 2>&1)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}

test__gt__run_c__return_based_on_arg_invalid() {
  (gt__run_c "${C_DIR}/return_based_on_arg.c" "invalid" 2>&1)
  local exit_code=$?

  # Should throw (exit with non-zero because of exit code 2)
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# =============================================================================
# ERROR HANDLING TESTS
# =============================================================================

test__gt__run_c__return_2_throws() {
  (gt__run_c "${C_DIR}/return_2.c" 2>&1)
  local exit_code=$?

  # Should throw because return code is not 0 or 10
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__gt__run_c__return_255_throws() {
  (gt__run_c "${C_DIR}/return_255.c" 2>&1)
  local exit_code=$?

  # Should throw because return code is not 0 or 10
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__gt__run_c__file_not_found() {
  (gt__run_c "${C_DIR}/nonexistent.c" 2>&1)
  local exit_code=$?

  assert_not_equals "0" "${exit_code}"
}

test__gt__run_c__not_c_file() {
  # Create a temporary non-.c file
  local temp_file="${C_DIR}/.tmp_test.txt"
  echo "not c code" > "${temp_file}"

  (gt__run_c "${temp_file}" 2>&1)
  local exit_code=$?

  rm -f "${temp_file}"

  assert_not_equals "0" "${exit_code}"
}

test__gt__run_c__compilation_error() {
  (gt__run_c "${C_DIR}/syntax_error.c" 2>&1)
  local exit_code=$?

  # Should fail during compilation
  assert_not_equals "0" "${exit_code}"
}

test__gt__run_c__no_arguments() {
  (gt__run_c 2>&1)
  local exit_code=$?

  # Should show help and return 0
  assert_equals "0" "${exit_code}"
}

test__gt__run_c__help_flag() {
  local output
  output=$(gt__run_c --help 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "Usage:" "${output}"
}

# =============================================================================
# COMPILATION CACHING TESTS
# =============================================================================

test__gt__run_c__creates_out_directory() {
  # Clean up first
  rm -rf "${C_DIR}/.out"

  local output
  output=$(gt__run_c "${C_DIR}/return_0.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "true" "$([ -d "${C_DIR}/.out" ] && echo true || echo false)"
}

test__gt__run_c__creates_binary_in_out_dir() {
  # Clean up first
  rm -f "${C_DIR}/.out/return_0.out"

  local output
  output=$(gt__run_c "${C_DIR}/return_0.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "true" "$([ -f "${C_DIR}/.out/return_0.out" ] && echo true || echo false)"
}

test__gt__run_c__recompiles_when_source_newer() {
  # Create temporary C file that prints val-1
  local temp_c_file="${C_DIR}/.tmp_recompile_test.c"
  local temp_binary="${C_DIR}/.out/.tmp_recompile_test.out"

  # Clean up any existing artifacts
  rm -f "${temp_c_file}" "${temp_binary}"

  # Write initial C program that prints val-1
  cat > "${temp_c_file}" << 'EOF'
#include <stdio.h>
int main() {
    printf("val-1\n");
    return 0;
}
EOF

  # First run - should compile and print val-1
  local output1
  output1=$(gt__run_c "${temp_c_file}" 2>/dev/null)
  local exit_code1=$?

  assert_equals "0" "${exit_code1}"
  assert_equals "val-1" "${output1}"

  # Modify the C file to print val-2
  sleep 0.1  # Ensure timestamp difference
  cat > "${temp_c_file}" << 'EOF'
#include <stdio.h>
int main() {
    printf("val-2\n");
    return 0;
}
EOF

  # Second run - should recompile and print val-2
  local output2
  output2=$(gt__run_c "${temp_c_file}" 2>/dev/null)
  local exit_code2=$?

  assert_equals "0" "${exit_code2}"
  assert_equals "val-2" "${output2}"

  # Clean up
  rm -f "${temp_c_file}" "${temp_binary}"
}

test__gt__run_c__skips_compilation_when_binary_current() {
  # First run to create binary
  gt__run_c "${C_DIR}/return_0.c" &>/dev/null

  # Make sure binary is newer than source
  sleep 0.1
  touch "${C_DIR}/.out/return_0.out"

  # Run again - should not recompile
  local output
  output=$(gt__run_c "${C_DIR}/return_0.c" 2>&1)

  assert_not_matches "Compiling" "${output}"
  assert_not_matches "Recompiling" "${output}"
}

# =============================================================================
# EDGE CASES
# =============================================================================

test__gt__run_c__relative_path() {
  (
    cd "${C_DIR}"
    local output
    output=$(gt__run_c "return_0.c" 2>&1)
    local exit_code=$?

    assert_equals "0" "${exit_code}"
  )
}

test__gt__run_c__absolute_path() {
  local output
  output=$(gt__run_c "${C_DIR}/return_0.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
}

test__gt__run_c__runs_multiple_times() {
  # Run the same program multiple times
  local exit_code1 exit_code2 exit_code3

  gt__run_c "${C_DIR}/return_0.c" &>/dev/null
  exit_code1=$?

  gt__run_c "${C_DIR}/return_0.c" &>/dev/null
  exit_code2=$?

  gt__run_c "${C_DIR}/return_0.c" &>/dev/null
  exit_code3=$?

  assert_equals "0" "${exit_code1}"
  assert_equals "0" "${exit_code2}"
  assert_equals "0" "${exit_code3}"
}

test__gt__run_c__concurrent_different_programs() {
  # This tests that different programs don't interfere
  local exit_code1 exit_code2

  gt__run_c "${C_DIR}/return_0.c" &>/dev/null
  exit_code1=$?

  gt__run_c "${C_DIR}/return_1.c" &>/dev/null
  exit_code2=$?

  assert_equals "0" "${exit_code1}"
  assert_equals "1" "${exit_code2}"
}

# =============================================================================
# ARGUMENT EDGE CASES
# =============================================================================

test__gt__run_c__arg_with_newlines() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_with_newlines.c" $'arg\nwith\nnewlines' 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "arg\[NEWLINE\]with\[NEWLINE\]newlines" "${output}"
}

test__gt__run_c__arg_with_tabs() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_with_newlines.c" $'arg\twith\ttabs' 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "arg\[TAB\]with\[TAB\]tabs" "${output}"
}

test__gt__run_c__arg_very_long() {
  # Create a 2000 character string
  local long_arg=$(printf 'A%.0s' {1..2000})

  local output
  output=$(gt__run_c "${C_DIR}/arg_very_long.c" "${long_arg}" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "Length: 2000" "${output}"
  assert_matches "First 10: AAAAAAAAAA" "${output}"
  assert_matches "Last 10: AAAAAAAAAA" "${output}"
}

test__gt__run_c__arg_unicode() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_unicode.c" "测试" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "测试" "${output}"
}

test__gt__run_c__arg_emoji() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_unicode.c" "emoji 🚀 test" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "emoji 🚀 test" "${output}"
}

test__gt__run_c__arg_looks_like_single_dash_flag() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_looks_like_flag.c" "-test" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "arg\[1\]: -test" "${output}"
}

test__gt__run_c__arg_looks_like_double_dash_flag() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_looks_like_flag.c" "--flag" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "arg\[1\]: --flag" "${output}"
}

test__gt__run_c__arg_multiple_flags() {
  local output
  output=$(gt__run_c "${C_DIR}/arg_looks_like_flag.c" "-a" "--long" "-xyz" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "argc: 4" "${output}"
  assert_matches "arg\[1\]: -a" "${output}"
  assert_matches "arg\[2\]: --long" "${output}"
  assert_matches "arg\[3\]: -xyz" "${output}"
}

# =============================================================================
# OUTPUT EDGE CASES
# =============================================================================

test__gt__run_c__output_very_long() {
  local output
  output=$(gt__run_c "${C_DIR}/output_very_long.c" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"

  # Check that output contains first and last lines
  assert_matches "Line 1" "${output}"
  assert_matches "Line 5000" "${output}"

  # Count lines to ensure all are present
  local line_count=$(echo "${output}" | wc -l | tr -d ' ')
  assert_equals "5000" "${line_count}"
}

test__gt__run_c__output_no_trailing_newline() {
  local output
  output=$(gt__run_c "${C_DIR}/output_no_trailing_newline.c" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "No trailing newline" "${output}"
}

test__gt__run_c__output_interleaved_streams() {
  local combined_output
  combined_output=$(gt__run_c "${C_DIR}/output_interleaved.c" 2>&1)
  local exit_code=$?

  assert_equals "0" "${exit_code}"

  # Verify both streams are present
  assert_matches "stdout 0" "${combined_output}"
  assert_matches "stderr 0" "${combined_output}"
  assert_matches "stdout 9" "${combined_output}"
  assert_matches "stderr 9" "${combined_output}"
}

# =============================================================================
# SIDE EFFECTS / FILE CREATION
# =============================================================================

test__gt__run_c__creates_file() {
  local test_file="${C_DIR}/.tmp_test_created_file.txt"

  # Clean up if exists
  rm -f "${test_file}"

  local output
  output=$(gt__run_c "${C_DIR}/creates_file.c" "${test_file}" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_matches "Created file:" "${output}"

  # Verify file exists
  assert_equals "true" "$([ -f "${test_file}" ] && echo true || echo false)"

  # Verify file content
  local file_content=$(cat "${test_file}")
  assert_matches "Test file created successfully" "${file_content}"

  # Clean up
  rm -f "${test_file}"
}

# =============================================================================
# RETURN CODE EDGE CASES
# =============================================================================

test__gt__run_c__return_negative() {
  # Negative returns typically wrap around (e.g., -1 becomes 255)
  (gt__run_c "${C_DIR}/return_negative.c" 2>&1)
  local exit_code=$?

  # Should throw because actual exit code will be 255 (not 0 or 10)
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__gt__run_c__return_256() {
  # 256 wraps to 0 on most systems (exit codes are modulo 256)
  local output
  output=$(gt__run_c "${C_DIR}/return_256.c" 2>&1)
  local exit_code=$?

  # 256 % 256 = 0, so this should succeed
  assert_equals "0" "${exit_code}"
}

test__gt__run_c__return_300() {
  # 300 % 256 = 44, so this should throw (not 0 or 10)
  (gt__run_c "${C_DIR}/return_300.c" 2>&1)
  local exit_code=$?

  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# =============================================================================
# ENVIRONMENT VARIABLES
# =============================================================================

test__gt__run_c__reads_existing_env_var() {
  # Use a well-known environment variable
  local output
  output=$(gt__run_c "${C_DIR}/reads_env_var.c" "HOME" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "${HOME}" "${output}"
}

test__gt__run_c__reads_custom_env_var() {
  # Set a custom environment variable
  export GT_TEST_VAR="test_value_12345"

  local output
  output=$(gt__run_c "${C_DIR}/reads_env_var.c" "GT_TEST_VAR" 2>/dev/null)
  local exit_code=$?

  assert_equals "0" "${exit_code}"
  assert_equals "test_value_12345" "${output}"

  # Clean up
  unset GT_TEST_VAR
}

test__gt__run_c__reads_nonexistent_env_var() {
  local output
  output=$(gt__run_c "${C_DIR}/reads_env_var.c" "NONEXISTENT_VAR_XYZ" 2>/dev/null)
  local exit_code=$?

  assert_equals "1" "${exit_code}"
  assert_matches "NOT_SET" "${output}"
}