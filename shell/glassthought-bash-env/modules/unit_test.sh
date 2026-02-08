_gt.bash_env.unit_test.run_single_bash_unit_test(){
  install_if_missing bash_unit

  # [Bash Unit](http://www.glassthought.com/notes/wj3ql6dra1i2hw6qyf2tfrk)
  bash_unit "${@:?}"
}
define_pipe_wrapped_function gt.bash_env.unit_test.run_single_bash_unit_test _gt.bash_env.unit_test.run_single_bash_unit_test

# Runs bash unit test on files that match criteria known to contain bash unit tests.
#
# ## Filters to remove:
# - Filters out /.git/
# - Filters out /node_modules/
#
# ## Filters to keep only
# - Paths that end with '*.sh'
# - Paths that match the $file_regex_to_include
# - Files that contain "test_" in their contents
#
# ## After filtering
# Runs bash unit test on each file.
#
# ## Output
# Returns 1 if any of the unit tests fail. 0 if all pass.
gt.bash_env.unit_test.recursively_find_bash_unit_tests_and_run_them(){
  local top_dir="${1:?top_dir}"
  local file_regex_to_include="${2:?file_regex_to_include}"

  # Create temporary file for storing the filtered file list
  local temp_file
  temp_file=$(make_tmp_file) || return 1

  # Write filtered files to temp file
  file_paths.print_paths_recursively "${top_dir:?}" "*.sh" \
  | gnu_grep -v "/.git/" \
  | gnu_grep -E "${file_regex_to_include:?}" \
  | gnu_grep -v "/node_modules/" \
  | filter.file.contents_contain "^test_" > "${temp_file}"

  # Process files using for loop
  for file in $(cat "${temp_file}"); do
    echo.log "Running unit test on file ${file}"

    _gt.bash_env.unit_test.run_single_bash_unit_test "${file}" || {
      echo.yellow "Unit test on file ${file} did not pass." >&2
      rm -f "${temp_file}"
      return 1
    }
  done

  # Clean up temp file
  rm -f "${temp_file}"
}
export -f gt.bash_env.unit_test.recursively_find_bash_unit_tests_and_run_them
