test__is_piped__returns_true_when_piped(){
  result=$(printf "line1\nline2\nline3" | is_piped; echo $?)
  expected=0

  assert_equals "${expected}" "${result}"
}

test__is_piped__returns_false_when_not_piped(){
  result=$(is_piped; echo $?)
  expected=1

  assert_equals "${expected}" "${result}"
}
