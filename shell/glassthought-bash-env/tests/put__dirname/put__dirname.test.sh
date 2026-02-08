#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Basic cases
test__put__dirname__simple_path(){
  local result
  local expected
  expected="$(dirname "/path/to/file.txt")"
  put__dirname result "/path/to/file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__nested_path(){
  local result
  local expected
  expected="$(dirname "/usr/local/bin/script.sh")"
  put__dirname result "/usr/local/bin/script.sh"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__relative_path(){
  local result
  local expected
  expected="$(dirname "foo/bar/baz.txt")"
  put__dirname result "foo/bar/baz.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__single_level_relative(){
  local result
  local expected
  expected="$(dirname "foo/bar.txt")"
  put__dirname result "foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: file in current directory (no slash)
test__put__dirname__no_slash(){
  local result
  local expected
  expected="$(dirname "file.txt")"
  put__dirname result "file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: root file
test__put__dirname__root_file(){
  local result
  local expected
  expected="$(dirname "/file.txt")"
  put__dirname result "/file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: trailing slash
test__put__dirname__trailing_slash(){
  local result
  local expected
  expected="$(dirname "/path/to/dir/")"
  put__dirname result "/path/to/dir/"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__multiple_trailing_slashes(){
  local result
  local expected
  expected="$(dirname "/path/to/dir///")"
  put__dirname result "/path/to/dir///"
  assert_equals "${expected}" "${result}"
}

# Edge case: root directory with trailing slash
test__put__dirname__root_with_trailing_slash(){
  local result
  local expected
  expected="$(dirname "/")"
  put__dirname result "/"
  assert_equals "${expected}" "${result}"
}

# Edge case: single dot (current directory)
test__put__dirname__current_directory_dot(){
  local result
  local expected
  expected="$(dirname ".")"
  put__dirname result "."
  assert_equals "${expected}" "${result}"
}

# Edge case: double dot (parent directory)
test__put__dirname__parent_directory_dotdot(){
  local result
  local expected
  expected="$(dirname "..")"
  put__dirname result ".."
  assert_equals "${expected}" "${result}"
}

# Edge case: path with double dots
test__put__dirname__path_with_dotdot(){
  local result
  local expected
  expected="$(dirname "/path/to/../file.txt")"
  put__dirname result "/path/to/../file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: relative path with leading dot
test__put__dirname__relative_with_leading_dot(){
  local result
  local expected
  expected="$(dirname "./foo/bar.txt")"
  put__dirname result "./foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: multiple consecutive slashes
test__put__dirname__multiple_consecutive_slashes(){
  local result
  local expected
  expected="$(dirname "/path//to///file.txt")"
  put__dirname result "/path//to///file.txt"
  assert_equals "${expected}" "${result}"
}

# Missing parameter tests
test__put__dirname__missing_variable_name(){
  (put__dirname "" "/path/to/file.txt")
  local exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__put__dirname__missing_path(){
  local result
  (put__dirname result "")
  local exit_code=$?
  assert_equals "1" "${exit_code}"
}

test__put__dirname__missing_both_params(){
  (put__dirname)
  local exit_code=$?
  assert_equals "1" "${exit_code}"
}

# Empty string edge case
test__put__dirname__empty_path_string(){
  local result
  (put__dirname result "")
  local exit_code=$?
  assert_equals "1" "${exit_code}"
}

# Complex paths
test__put__dirname__hidden_file(){
  local result
  local expected
  expected="$(dirname "/path/to/.hidden")"
  put__dirname result "/path/to/.hidden"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__hidden_directory(){
  local result
  local expected
  expected="$(dirname "/path/.hidden/file.txt")"
  put__dirname result "/path/.hidden/file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__extension_with_multiple_dots(){
  local result
  local expected
  expected="$(dirname "/path/to/archive.tar.gz")"
  put__dirname result "/path/to/archive.tar.gz"
  assert_equals "${expected}" "${result}"
}

# Spaces in path
test__put__dirname__path_with_spaces(){
  local result
  local expected
  expected="$(dirname "/path/to/my file.txt")"
  put__dirname result "/path/to/my file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__directory_with_spaces(){
  local result
  local expected
  expected="$(dirname "/path/my dir/file.txt")"
  put__dirname result "/path/my dir/file.txt"
  assert_equals "${expected}" "${result}"
}

# Whitespace edge cases
test__put__dirname__path_with_tabs(){
  local result
  local expected
  expected="$(dirname "/path/to/my	file.txt")"  # Tab character
  put__dirname result "/path/to/my	file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_newline(){
  local result
  local expected
  local path=$'/path/to/my\nfile.txt'  # Newline in filename
  expected="$(dirname "$path")"
  put__dirname result "$path"
  assert_equals "${expected}" "${result}"
}

# Very long paths
test__put__dirname__very_long_path(){
  local result
  local expected
  local long_path="/a/b/c/d/e/f/g/h/i/j/k/l/m/n/o/p/q/r/s/t/u/v/w/x/y/z/file.txt"
  expected="$(dirname "${long_path}")"
  put__dirname result "${long_path}"
  assert_equals "${expected}" "${result}"
}

# Special characters in filenames
test__put__dirname__path_with_special_chars(){
  local result
  local expected
  expected="$(dirname "/path/to/file-name_123.txt")"
  put__dirname result "/path/to/file-name_123.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_at_sign(){
  local result
  local expected
  expected="$(dirname "/path/to/user@host.txt")"
  put__dirname result "/path/to/user@host.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_hash(){
  local result
  local expected
  expected="$(dirname "/path/to/file#123.txt")"
  put__dirname result "/path/to/file#123.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_parentheses(){
  local result
  local expected
  expected="$(dirname "/path/to/file(1).txt")"
  put__dirname result "/path/to/file(1).txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_brackets(){
  local result
  local expected
  expected="$(dirname "/path/to/file[draft].txt")"
  put__dirname result "/path/to/file[draft].txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_ampersand(){
  local result
  local expected
  expected="$(dirname "/path/to/rock&roll.txt")"
  put__dirname result "/path/to/rock&roll.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_dollar_sign(){
  local result
  local expected
  expected="$(dirname "/path/to/\$money.txt")"
  put__dirname result "/path/to/\$money.txt"
  assert_equals "${expected}" "${result}"
}

# Multiple dots in directory names
test__put__dirname__directory_with_dots(){
  local result
  local expected
  expected="$(dirname "/path/to/my.dir.name/file.txt")"
  put__dirname result "/path/to/my.dir.name/file.txt"
  assert_equals "${expected}" "${result}"
}

# Unicode/international characters (if your system supports them)
test__put__dirname__unicode_path(){
  local result
  local expected
  expected="$(dirname "/path/to/文件.txt")"
  put__dirname result "/path/to/文件.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__emoji_in_path(){
  local result
  local expected
  expected="$(dirname "/path/to/😀file.txt")"
  put__dirname result "/path/to/😀file.txt"
  assert_equals "${expected}" "${result}"
}

# Absolute path edge cases
test__put__dirname__double_leading_slash(){
  local result
  local expected
  expected="$(dirname "//path/to/file.txt")"
  put__dirname result "//path/to/file.txt"
  assert_equals "${expected}" "${result}"
}

# Relative path variations
test__put__dirname__relative_parent_with_file(){
  local result
  local expected
  expected="$(dirname "../file.txt")"
  put__dirname result "../file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__relative_multiple_parents(){
  local result
  local expected
  expected="$(dirname "../../file.txt")"
  put__dirname result "../../file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__relative_current_parent_mix(){
  local result
  local expected
  expected="$(dirname "./../foo/bar.txt")"
  put__dirname result "./../foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Path components that look like options
test__put__dirname__path_with_dash(){
  local result
  local expected
  expected="$(dirname "/path/to/-file.txt")"
  put__dirname result "/path/to/-file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__path_with_double_dash(){
  local result
  local expected
  expected="$(dirname "/path/to/--file.txt")"
  put__dirname result "/path/to/--file.txt"
  assert_equals "${expected}" "${result}"
}

# No file extension
test__put__dirname__no_extension(){
  local result
  local expected
  expected="$(dirname "/path/to/filename")"
  put__dirname result "/path/to/filename"
  assert_equals "${expected}" "${result}"
}

# Just dots as filename
test__put__dirname__triple_dot_file(){
  local result
  local expected
  expected="$(dirname "/path/to/...")"
  put__dirname result "/path/to/..."
  assert_equals "${expected}" "${result}"
}

# Backslashes (though not typical path separators in Unix)
test__put__dirname__backslash_in_name(){
  local result
  local expected
  expected="$(dirname '/path/to/file\name.txt')"
  put__dirname result '/path/to/file\name.txt'
  assert_equals "${expected}" "${result}"
}

# Single character paths
test__put__dirname__single_char_filename(){
  local result
  local expected
  expected="$(dirname "a")"
  put__dirname result "a"
  assert_equals "${expected}" "${result}"
}

test__put__dirname__single_char_directory(){
  local result
  local expected
  expected="$(dirname "/a/b")"
  put__dirname result "/a/b"
  assert_equals "${expected}" "${result}"
}

# Path with only slashes and a filename
test__put__dirname__root_subdir_file(){
  local result
  local expected
  expected="$(dirname "/a/file.txt")"
  put__dirname result "/a/file.txt"
  assert_equals "${expected}" "${result}"
}