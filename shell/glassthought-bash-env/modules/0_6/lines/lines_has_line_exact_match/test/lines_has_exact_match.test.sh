test__has_match(){
  echo -e "alpha\nbeta\ngamma" | lines.has_exact_match "beta"
  local exit_code=$?
  assert_equals "0" "${exit_code}"
}

test__no_match(){
  echo -e "alpha\nbeta\ngamma" | lines.has_exact_match "delta"
  local exit_code=$?
  assert_equals "1" "${exit_code}"
}
