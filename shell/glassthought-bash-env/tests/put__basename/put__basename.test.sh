#!/usr/bin/env bash

# Allow 'throw' function to work with unit tests by exiting instead of interrupting.
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

# Basic cases
test__put__basename__simple_path(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt")"
  put__basename result "/path/to/file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__nested_path(){
  local result
  local expected
  expected="$(basename "/usr/local/bin/script.sh")"
  put__basename result "/usr/local/bin/script.sh"
  assert_equals "${expected}" "${result}"
}

test__put__basename__relative_path(){
  local result
  local expected
  expected="$(basename "foo/bar/baz.txt")"
  put__basename result "foo/bar/baz.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__single_level_relative(){
  local result
  local expected
  expected="$(basename "foo/bar.txt")"
  put__basename result "foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: file in current directory (no slash)
test__put__basename__no_slash(){
  local result
  local expected
  expected="$(basename "file.txt")"
  put__basename result "file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: root file
test__put__basename__root_file(){
  local result
  local expected
  expected="$(basename "/file.txt")"
  put__basename result "/file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: trailing slash
test__put__basename__trailing_slash(){
  local result
  local expected
  expected="$(basename "/path/to/dir/")"
  put__basename result "/path/to/dir/"
  assert_equals "${expected}" "${result}"
}

test__put__basename__multiple_trailing_slashes(){
  local result
  local expected
  expected="$(basename "/path/to/dir///")"
  put__basename result "/path/to/dir///"
  assert_equals "${expected}" "${result}"
}

# Edge case: root directory
test__put__basename__root_directory(){
  local result
  local expected
  expected="$(basename "/")"
  put__basename result "/"
  assert_equals "${expected}" "${result}"
}

# Edge case: root directory with trailing slash
test__put__basename__root_with_trailing_slash(){
  local result
  local expected
  expected="$(basename "///")"
  put__basename result "///"
  assert_equals "${expected}" "${result}"
}

# Edge case: single dot (current directory)
test__put__basename__current_directory_dot(){
  local result
  local expected
  expected="$(basename ".")"
  put__basename result "."
  assert_equals "${expected}" "${result}"
}

# Edge case: double dot (parent directory)
test__put__basename__parent_directory_dotdot(){
  local result
  local expected
  expected="$(basename "..")"
  put__basename result ".."
  assert_equals "${expected}" "${result}"
}

# Edge case: path with double dots
test__put__basename__path_with_dotdot(){
  local result
  local expected
  expected="$(basename "/path/to/../file.txt")"
  put__basename result "/path/to/../file.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: relative path with leading dot
test__put__basename__relative_with_leading_dot(){
  local result
  local expected
  expected="$(basename "./foo/bar.txt")"
  put__basename result "./foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: multiple consecutive slashes
test__put__basename__multiple_consecutive_slashes(){
  local result
  local expected
  expected="$(basename "/path//to///file.txt")"
  put__basename result "/path//to///file.txt"
  assert_equals "${expected}" "${result}"
}

# Missing parameter tests
test__put__basename__missing_variable_name(){
  (put__basename "" "/path/to/file.txt")
  local exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__put__basename__missing_path(){
  local result
  (put__basename result "")
  local exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

test__put__basename__missing_both_params(){
  (put__basename)
  local exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Empty string edge case
test__put__basename__empty_path_string(){
  local result
  (put__basename result "")
  local exit_code=$?
  assert_equals "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "${exit_code}"
}

# Complex paths
test__put__basename__hidden_file(){
  local result
  local expected
  expected="$(basename "/path/to/.hidden")"
  put__basename result "/path/to/.hidden"
  assert_equals "${expected}" "${result}"
}

test__put__basename__hidden_directory(){
  local result
  local expected
  expected="$(basename "/path/.hidden/file.txt")"
  put__basename result "/path/.hidden/file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__extension_with_multiple_dots(){
  local result
  local expected
  expected="$(basename "/path/to/archive.tar.gz")"
  put__basename result "/path/to/archive.tar.gz"
  assert_equals "${expected}" "${result}"
}

# Spaces in path
test__put__basename__path_with_spaces(){
  local result
  local expected
  expected="$(basename "/path/to/my file.txt")"
  put__basename result "/path/to/my file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__directory_with_spaces(){
  local result
  local expected
  expected="$(basename "/path/my dir/file.txt")"
  put__basename result "/path/my dir/file.txt"
  assert_equals "${expected}" "${result}"
}

# Whitespace edge cases
test__put__basename__path_with_tabs(){
  local result
  local expected
  expected="$(basename "/path/to/my	file.txt")"  # Tab character
  put__basename result "/path/to/my	file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_newline(){
  local result
  local expected
  local path=$'/path/to/my\nfile.txt'  # Newline in filename
  expected="$(basename "$path")"
  put__basename result "$path"
  assert_equals "${expected}" "${result}"
}

# Very long paths
test__put__basename__very_long_path(){
  local result
  local expected
  local long_path="/a/b/c/d/e/f/g/h/i/j/k/l/m/n/o/p/q/r/s/t/u/v/w/x/y/z/file.txt"
  expected="$(basename "${long_path}")"
  put__basename result "${long_path}"
  assert_equals "${expected}" "${result}"
}

# Special characters in filenames
test__put__basename__path_with_special_chars(){
  local result
  local expected
  expected="$(basename "/path/to/file-name_123.txt")"
  put__basename result "/path/to/file-name_123.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_at_sign(){
  local result
  local expected
  expected="$(basename "/path/to/user@host.txt")"
  put__basename result "/path/to/user@host.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_hash(){
  local result
  local expected
  expected="$(basename "/path/to/file#123.txt")"
  put__basename result "/path/to/file#123.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_parentheses(){
  local result
  local expected
  expected="$(basename "/path/to/file(1).txt")"
  put__basename result "/path/to/file(1).txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_brackets(){
  local result
  local expected
  expected="$(basename "/path/to/file[draft].txt")"
  put__basename result "/path/to/file[draft].txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_ampersand(){
  local result
  local expected
  expected="$(basename "/path/to/rock&roll.txt")"
  put__basename result "/path/to/rock&roll.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_dollar_sign(){
  local result
  local expected
  expected="$(basename "/path/to/\$money.txt")"
  put__basename result "/path/to/\$money.txt"
  assert_equals "${expected}" "${result}"
}

# Multiple dots in directory names
test__put__basename__directory_with_dots(){
  local result
  local expected
  expected="$(basename "/path/to/my.dir.name/file.txt")"
  put__basename result "/path/to/my.dir.name/file.txt"
  assert_equals "${expected}" "${result}"
}

# Unicode/international characters (if your system supports them)
test__put__basename__unicode_path(){
  local result
  local expected
  expected="$(basename "/path/to/��.txt")"
  put__basename result "/path/to/��.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__emoji_in_path(){
  local result
  local expected
  expected="$(basename "/path/to/= file.txt")"
  put__basename result "/path/to/= file.txt"
  assert_equals "${expected}" "${result}"
}

# Absolute path edge cases
test__put__basename__double_leading_slash(){
  local result
  local expected
  expected="$(basename "//path/to/file.txt")"
  put__basename result "//path/to/file.txt"
  assert_equals "${expected}" "${result}"
}

# Relative path variations
test__put__basename__relative_parent_with_file(){
  local result
  local expected
  expected="$(basename "../file.txt")"
  put__basename result "../file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__relative_multiple_parents(){
  local result
  local expected
  expected="$(basename "../../file.txt")"
  put__basename result "../../file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__relative_current_parent_mix(){
  local result
  local expected
  expected="$(basename "./../foo/bar.txt")"
  put__basename result "./../foo/bar.txt"
  assert_equals "${expected}" "${result}"
}

# Path components that look like options
test__put__basename__path_with_dash(){
  local result
  local expected
  expected="$(basename "/path/to/-file.txt")"
  put__basename result "/path/to/-file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_double_dash(){
  local result
  local expected
  expected="$(basename "/path/to/--file.txt")"
  put__basename result "/path/to/--file.txt"
  assert_equals "${expected}" "${result}"
}

# No file extension
test__put__basename__no_extension(){
  local result
  local expected
  expected="$(basename "/path/to/filename")"
  put__basename result "/path/to/filename"
  assert_equals "${expected}" "${result}"
}

# Just dots as filename
test__put__basename__triple_dot_file(){
  local result
  local expected
  expected="$(basename "/path/to/...")"
  put__basename result "/path/to/..."
  assert_equals "${expected}" "${result}"
}

# Backslashes (though not typical path separators in Unix)
test__put__basename__backslash_in_name(){
  local result
  local expected
  expected="$(basename '/path/to/file\name.txt')"
  put__basename result '/path/to/file\name.txt'
  assert_equals "${expected}" "${result}"
}

# Single character paths
test__put__basename__single_char_filename(){
  local result
  local expected
  expected="$(basename "a")"
  put__basename result "a"
  assert_equals "${expected}" "${result}"
}

test__put__basename__single_char_directory(){
  local result
  local expected
  expected="$(basename "/a/b")"
  put__basename result "/a/b"
  assert_equals "${expected}" "${result}"
}

# Path with only slashes and a filename
test__put__basename__root_subdir_file(){
  local result
  local expected
  expected="$(basename "/a/file.txt")"
  put__basename result "/a/file.txt"
  assert_equals "${expected}" "${result}"
}

# Suffix removal tests (third parameter)
test__put__basename__with_suffix_simple(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt" ".txt")"
  put__basename result "/path/to/file.txt" ".txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_tar_gz(){
  local result
  local expected
  expected="$(basename "/path/to/archive.tar.gz" ".tar.gz")"
  put__basename result "/path/to/archive.tar.gz" ".tar.gz"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_partial(){
  local result
  local expected
  expected="$(basename "/path/to/archive.tar.gz" ".gz")"
  put__basename result "/path/to/archive.tar.gz" ".gz"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_no_match(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt" ".jpg")"
  put__basename result "/path/to/file.txt" ".jpg"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_no_dot(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt" "txt")"
  put__basename result "/path/to/file.txt" "txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_entire_name(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt" "file.txt")"
  put__basename result "/path/to/file.txt" "file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_empty(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt" "")"
  put__basename result "/path/to/file.txt" ""
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_hidden_file(){
  local result
  local expected
  expected="$(basename "/path/to/.bashrc" "rc")"
  put__basename result "/path/to/.bashrc" "rc"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_special_chars(){
  local result
  local expected
  expected="$(basename "/path/to/file[1].txt" "[1].txt")"
  put__basename result "/path/to/file[1].txt" "[1].txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__with_suffix_longer_than_name(){
  local result
  local expected
  expected="$(basename "/path/to/a.txt" "verylongsuffix.txt")"
  put__basename result "/path/to/a.txt" "verylongsuffix.txt"
  assert_equals "${expected}" "${result}"
}

# Suffix with trailing slash in path
test__put__basename__with_suffix_and_trailing_slash(){
  local result
  local expected
  expected="$(basename "/path/to/file.txt/" ".txt")"
  put__basename result "/path/to/file.txt/" ".txt"
  assert_equals "${expected}" "${result}"
}

# Edge case: basename is just the suffix
test__put__basename__basename_equals_suffix(){
  local result
  local expected
  expected="$(basename "/path/to/.txt" ".txt")"
  put__basename result "/path/to/.txt" ".txt"
  assert_equals "${expected}" "${result}"
}

# Suffix with multiple dots
test__put__basename__suffix_multiple_extensions(){
  local result
  local expected
  expected="$(basename "backup.tar.gz.bak" ".bak")"
  put__basename result "backup.tar.gz.bak" ".bak"
  assert_equals "${expected}" "${result}"
}

# Whitespace in suffix
test__put__basename__suffix_with_space(){
  local result
  local expected
  expected="$(basename "/path/to/my file.txt" " file.txt")"
  put__basename result "/path/to/my file.txt" " file.txt"
  assert_equals "${expected}" "${result}"
}

# Path ending with slash, no actual filename
test__put__basename__directory_path_with_slash(){
  local result
  local expected
  expected="$(basename "/path/to/directory/")"
  put__basename result "/path/to/directory/"
  assert_equals "${expected}" "${result}"
}

# Additional edge cases for completeness
test__put__basename__only_extension(){
  local result
  local expected
  expected="$(basename ".gitignore")"
  put__basename result ".gitignore"
  assert_equals "${expected}" "${result}"
}

test__put__basename__only_extension_with_suffix(){
  local result
  local expected
  expected="$(basename ".gitignore" "ignore")"
  put__basename result ".gitignore" "ignore"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_is_single_slash(){
  local result
  local expected
  expected="$(basename "/")"
  put__basename result "/"
  assert_equals "${expected}" "${result}"
}

test__put__basename__two_slashes(){
  local result
  local expected
  expected="$(basename "//")"
  put__basename result "//"
  assert_equals "${expected}" "${result}"
}

# Suffix Edge Cases - Multiple occurrences
test__put__basename__suffix_multiple_occurrences(){
  local result
  local expected
  expected="$(basename "test.txt.txt" ".txt")"
  put__basename result "test.txt.txt" ".txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_in_middle_not_end(){
  local result
  local expected
  expected="$(basename "file.txt.backup" ".txt")"
  put__basename result "file.txt.backup" ".txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_is_just_dot(){
  local result
  local expected
  expected="$(basename "file." ".")"
  put__basename result "file." "."
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_with_asterisk(){
  local result
  local expected
  expected="$(basename "file*.txt" "*.txt")"
  put__basename result "file*.txt" "*.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_with_question_mark(){
  local result
  local expected
  expected="$(basename "file?.txt" "?.txt")"
  put__basename result "file?.txt" "?.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_with_pipe(){
  local result
  local expected
  expected="$(basename "file|bar.txt" "|bar.txt")"
  put__basename result "file|bar.txt" "|bar.txt"
  assert_equals "${expected}" "${result}"
}

# Path Structure Edge Cases
test__put__basename__only_dots_and_slashes(){
  local result
  local expected
  expected="$(basename "/../../../")"
  put__basename result "/../../../"
  assert_equals "${expected}" "${result}"
}

test__put__basename__slash_dot_slash_dot(){
  local result
  local expected
  expected="$(basename "/././.")"
  put__basename result "/././."
  assert_equals "${expected}" "${result}"
}

test__put__basename__tilde_in_path(){
  local result
  local expected
  expected="$(basename "~/file.txt")"
  put__basename result "~/file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__directory_name_is_spaces(){
  local result
  local expected
  expected="$(basename "/path/  /file.txt")"
  put__basename result "/path/  /file.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__very_long_basename(){
  local result
  local expected
  local long_name=$(printf 'a%.0s' {1..1000})
  expected="$(basename "/path/${long_name}.txt")"
  put__basename result "/path/${long_name}.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_carriage_return(){
  local result
  local expected
  local path=$'/path/to/my\rfile.txt'
  expected="$(basename "$path")"
  put__basename result "$path"
  assert_equals "${expected}" "${result}"
}

test__put__basename__path_with_bell_char(){
  local result
  local expected
  local path=$'/path/to/my\afile.txt'
  expected="$(basename "$path")"
  put__basename result "$path"
  assert_equals "${expected}" "${result}"
}

# Trailing Slash Variations
test__put__basename__trailing_slash_with_dot_slash(){
  local result
  local expected
  expected="$(basename "/path/to/dir/./")"
  put__basename result "/path/to/dir/./"
  assert_equals "${expected}" "${result}"
}

test__put__basename__trailing_slash_with_dotdot(){
  local result
  local expected
  expected="$(basename "/path/to/dir/../")"
  put__basename result "/path/to/dir/../"
  assert_equals "${expected}" "${result}"
}

test__put__basename__extremely_many_trailing_slashes(){
  local result
  local expected
  local path="/path///////////////////////////////////////"
  expected="$(basename "$path")"
  put__basename result "$path"
  assert_equals "${expected}" "${result}"
}

# Suffix + Trailing Slash Combinations
test__put__basename__multiple_trailing_slashes_with_suffix(){
  local result
  local expected
  expected="$(basename "/path/file.txt///" ".txt")"
  put__basename result "/path/file.txt///" ".txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__trailing_slash_suffix_matches_dir(){
  local result
  local expected
  expected="$(basename "/path/to/mydir/" "dir")"
  put__basename result "/path/to/mydir/" "dir"
  assert_equals "${expected}" "${result}"
}

# Special Character Combinations
test__put__basename__double_quote_in_name(){
  local result
  local expected
  expected="$(basename '/path/to/file"name.txt')"
  put__basename result '/path/to/file"name.txt'
  assert_equals "${expected}" "${result}"
}

test__put__basename__single_quote_in_name(){
  local result
  local expected
  expected="$(basename "/path/to/file'name.txt")"
  put__basename result "/path/to/file'name.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__asterisk_in_filename(){
  local result
  local expected
  expected="$(basename "/path/to/*.txt")"
  put__basename result "/path/to/*.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__question_mark_in_filename(){
  local result
  local expected
  expected="$(basename "/path/to/file?.txt")"
  put__basename result "/path/to/file?.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__pipe_in_filename(){
  local result
  local expected
  expected="$(basename "/path/to/file|name.txt")"
  put__basename result "/path/to/file|name.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__semicolon_in_filename(){
  local result
  local expected
  expected="$(basename "/path/to/file;name.txt")"
  put__basename result "/path/to/file;name.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__colon_in_filename(){
  local result
  local expected
  expected="$(basename "/path/to/file:name.txt")"
  put__basename result "/path/to/file:name.txt"
  assert_equals "${expected}" "${result}"
}

# Zero-length Components
test__put__basename__only_slashes_many(){
  local result
  local expected
  expected="$(basename "////")"
  put__basename result "////"
  assert_equals "${expected}" "${result}"
}

test__put__basename__single_dot_with_suffix(){
  local result
  local expected
  expected="$(basename "/path/to/." ".")"
  put__basename result "/path/to/." "."
  assert_equals "${expected}" "${result}"
}

# Unicode Edge Cases
test__put__basename__arabic_text(){
  local result
  local expected
  expected="$(basename "/path/to/مرحبا.txt")"
  put__basename result "/path/to/مرحبا.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__hebrew_text(){
  local result
  local expected
  expected="$(basename "/path/to/שלום.txt")"
  put__basename result "/path/to/שלום.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__emoji_with_modifier(){
  local result
  local expected
  expected="$(basename "/path/to/👨‍👩‍👧‍👦.txt")"
  put__basename result "/path/to/👨‍👩‍👧‍👦.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__combining_diacritics(){
  local result
  local expected
  expected="$(basename "/path/to/café.txt")"  # e with combining accent
  put__basename result "/path/to/café.txt"
  assert_equals "${expected}" "${result}"
}

# Additional glob pattern tests with suffix
test__put__basename__suffix_with_curly_braces(){
  local result
  local expected
  expected="$(basename "file{1,2}.txt" "{1,2}.txt")"
  put__basename result "file{1,2}.txt" "{1,2}.txt"
  assert_equals "${expected}" "${result}"
}

test__put__basename__suffix_partial_match_should_not_remove(){
  local result
  local expected
  expected="$(basename "file.txtension" ".txt")"
  put__basename result "file.txtension" ".txt"
  assert_equals "${expected}" "${result}"
}