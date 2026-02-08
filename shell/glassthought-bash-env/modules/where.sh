is_under_bash_unit() {
  # Check for core bash_unit functions
  # All must exist for this to return true (0)
  # Core assertion functions
  shell.is_command_defined assert || return 1
  shell.is_command_defined assert_equals || return 1
  shell.is_command_defined assert_not_equals || return 1
  shell.is_command_defined assert_fail || return 1
  shell.is_command_defined assert_status_code || return 1

  # Mock/fake functionality (very distinctive)
  shell.is_command_defined fake || return 1

  # bash_unit notification functions
  shell.is_command_defined notify_test_succeeded || return 1
  shell.is_command_defined notify_test_failed || return 1

  return 0 # All checks passed, we're under bash_unit
}
export -f is_under_bash_unit