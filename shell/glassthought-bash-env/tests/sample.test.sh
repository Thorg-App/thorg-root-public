# Correct example of a bash unit test.
test__sample_test1(){
  assert_equals "1" "1"
}

# This is incorrectly written test. It will NOT run.
# Test needs to start with 'test_' for bash unit.
this_is_not_a_test(){
  assert_equals "1" "2"
}




