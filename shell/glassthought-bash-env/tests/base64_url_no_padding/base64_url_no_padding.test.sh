#!/usr/bin/env bash

# Tests for base64_url_encode_no_padding and base64_url_decode_no_padding
# Test vectors match Kotlin AsgardBase64UrlSpec for cross-platform consistency

export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY="${TRUE:?}"

# --- Encode Tests ---

test__base64_url_encode__empty_string() {
  local result
  result=$(base64_url_encode_no_padding "")
  assert_equals "" "${result}"
}

test__base64_url_encode__single_slash() {
  local result
  result=$(base64_url_encode_no_padding "/")
  assert_equals "Lw" "${result}"
}

test__base64_url_encode__unix_path() {
  local result
  result=$(base64_url_encode_no_padding "/home/user")
  assert_equals "L2hvbWUvdXNlcg" "${result}"
}

test__base64_url_encode__windows_path() {
  local result
  result=$(base64_url_encode_no_padding 'C:\Users\Name')
  assert_equals "QzpcVXNlcnNcTmFtZQ" "${result}"
}

test__base64_url_encode__single_char() {
  local result
  result=$(base64_url_encode_no_padding "a")
  assert_equals "YQ" "${result}"
}

test__base64_url_encode__two_chars() {
  local result
  result=$(base64_url_encode_no_padding "ab")
  assert_equals "YWI" "${result}"
}

test__base64_url_encode__three_chars() {
  local result
  result=$(base64_url_encode_no_padding "abc")
  assert_equals "YWJj" "${result}"
}

test__base64_url_encode__question_marks_underscore_substitution() {
  # Tests / -> _ substitution in base64url
  local result
  result=$(base64_url_encode_no_padding "????")
  assert_equals "Pz8_Pw" "${result}"
}

test__base64_url_encode__greater_than_dash_substitution() {
  # Tests + -> - substitution in base64url
  local result
  result=$(base64_url_encode_no_padding ">>>>>>")
  assert_equals "Pj4-Pj4-" "${result}"
}

test__base64_url_encode__chinese_chars() {
  local result
  result=$(base64_url_encode_no_padding "用户")
  assert_equals "55So5oi3" "${result}"
}

test__base64_url_encode__mixed_unicode_path() {
  local result
  result=$(base64_url_encode_no_padding "/home/用户/文档")
  assert_equals "L2hvbWUv55So5oi3L-aWh-ahow" "${result}"
}

test__base64_url_encode__multi_language() {
  local result
  result=$(base64_url_encode_no_padding "日本語/한국어/العربية")
  assert_equals "5pel5pys6KqeL-2VnOq1reyWtC_Yp9mE2LnYsdio2YrYqQ" "${result}"
}

test__base64_url_encode__special_filesystem_chars() {
  local result
  result=$(base64_url_encode_no_padding "file:name*with?special<chars>")
  assert_equals "ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4" "${result}"
}

test__base64_url_encode__spaces() {
  local result
  result=$(base64_url_encode_no_padding "path with spaces")
  assert_equals "cGF0aCB3aXRoIHNwYWNlcw" "${result}"
}

test__base64_url_encode__tabs() {
  local result
  result=$(printf 'path\twith\ttabs' | base64_url_encode_no_padding "$(cat)")
  # Alternative approach that preserves tabs
  result=$(base64_url_encode_no_padding $'path\twith\ttabs')
  assert_equals "cGF0aAl3aXRoCXRhYnM" "${result}"
}

test__base64_url_encode__long_path() {
  local result
  result=$(base64_url_encode_no_padding "/home/nickolay/projects/thorg/src/main/kotlin/com/thorg")
  assert_equals "L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw" "${result}"
}

# --- Decode Tests ---

test__base64_url_decode__empty_string() {
  local result
  result=$(base64_url_decode_no_padding "")
  assert_equals "" "${result}"
}

test__base64_url_decode__single_slash() {
  local result
  result=$(base64_url_decode_no_padding "Lw")
  assert_equals "/" "${result}"
}

test__base64_url_decode__unix_path() {
  local result
  result=$(base64_url_decode_no_padding "L2hvbWUvdXNlcg")
  assert_equals "/home/user" "${result}"
}

test__base64_url_decode__windows_path() {
  local result
  result=$(base64_url_decode_no_padding "QzpcVXNlcnNcTmFtZQ")
  assert_equals 'C:\Users\Name' "${result}"
}

test__base64_url_decode__single_char() {
  local result
  result=$(base64_url_decode_no_padding "YQ")
  assert_equals "a" "${result}"
}

test__base64_url_decode__two_chars() {
  local result
  result=$(base64_url_decode_no_padding "YWI")
  assert_equals "ab" "${result}"
}

test__base64_url_decode__three_chars() {
  local result
  result=$(base64_url_decode_no_padding "YWJj")
  assert_equals "abc" "${result}"
}

test__base64_url_decode__question_marks() {
  local result
  result=$(base64_url_decode_no_padding "Pz8_Pw")
  assert_equals "????" "${result}"
}

test__base64_url_decode__greater_than_signs() {
  local result
  result=$(base64_url_decode_no_padding "Pj4-Pj4-")
  assert_equals ">>>>>>" "${result}"
}

test__base64_url_decode__chinese_chars() {
  local result
  result=$(base64_url_decode_no_padding "55So5oi3")
  assert_equals "用户" "${result}"
}

test__base64_url_decode__mixed_unicode_path() {
  local result
  result=$(base64_url_decode_no_padding "L2hvbWUv55So5oi3L-aWh-ahow")
  assert_equals "/home/用户/文档" "${result}"
}

test__base64_url_decode__multi_language() {
  local result
  result=$(base64_url_decode_no_padding "5pel5pys6KqeL-2VnOq1reyWtC_Yp9mE2LnYsdio2YrYqQ")
  assert_equals "日本語/한국어/العربية" "${result}"
}

test__base64_url_decode__special_filesystem_chars() {
  local result
  result=$(base64_url_decode_no_padding "ZmlsZTpuYW1lKndpdGg_c3BlY2lhbDxjaGFycz4")
  assert_equals "file:name*with?special<chars>" "${result}"
}

test__base64_url_decode__spaces() {
  local result
  result=$(base64_url_decode_no_padding "cGF0aCB3aXRoIHNwYWNlcw")
  assert_equals "path with spaces" "${result}"
}

test__base64_url_decode__tabs() {
  local result
  result=$(base64_url_decode_no_padding "cGF0aAl3aXRoCXRhYnM")
  assert_equals $'path\twith\ttabs' "${result}"
}

test__base64_url_decode__long_path() {
  local result
  result=$(base64_url_decode_no_padding "L2hvbWUvbmlja29sYXkvcHJvamVjdHMvdGhvcmcvc3JjL21haW4va290bGluL2NvbS90aG9yZw")
  assert_equals "/home/nickolay/projects/thorg/src/main/kotlin/com/thorg" "${result}"
}

# --- Round-trip Tests ---

test__base64_url__roundtrip_simple() {
  local original="/home/user/documents"
  local encoded
  local decoded
  encoded=$(base64_url_encode_no_padding "${original}")
  decoded=$(base64_url_decode_no_padding "${encoded}")
  assert_equals "${original}" "${decoded}"
}

test__base64_url__roundtrip_unicode() {
  local original="日本語/한국어/العربية"
  local encoded
  local decoded
  encoded=$(base64_url_encode_no_padding "${original}")
  decoded=$(base64_url_decode_no_padding "${encoded}")
  assert_equals "${original}" "${decoded}"
}

# --- Error Cases ---

test__base64_url_encode__missing_argument_fails() {
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "base64_url_encode_no_padding 2>/dev/null"
}

test__base64_url_decode__missing_argument_fails() {
  assert_status_code "${_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY__EXIT_CODE:?}" "base64_url_decode_no_padding 2>/dev/null"
}
