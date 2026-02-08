# Bash Unit Testing Documentation

This document provides guidance on writing and running bash unit tests in this package using the bash_unit framework.

## Overview

The bash unit testing framework automatically discovers and runs tests for shell functions. Tests are written as bash functions with specific naming conventions and use assertion functions to verify expected behavior.

## Test Discovery

The framework automatically finds test files by:
- Scanning for `*.sh` files recursively
- Filtering out `.git/` and `node_modules/` directories
- Including files containing functions that start with `test_`

## Test Naming Convention

**IMPORTANT:** Test functions MUST start with `test_` prefix to be discovered and executed.

```bash
# ✅ CORRECT - This will run
test__sample_test1(){
  assert_equals "1" "1"
}

# ❌ INCORRECT - This will NOT run (missing test_ prefix)
this_is_not_a_test(){
  assert_equals "1" "2"
}
```

## Running Tests

### Tests run as part of the build
```bash
./build.sh
```

## Available Assertions

### Basic Assertions

#### `assert_equals "expected" "actual"`
Compares two values for equality.
```bash
test__basic_equality(){
  assert_equals "hello" "hello"
  assert_equals "1" "1"
}
```

#### `assert_true <condition>`
Asserts that a condition evaluates to true.
```bash
test__condition_is_true(){
  assert_true "[ 1 -eq 1 ]"
  assert_true "test -f /etc/passwd"
}
```

#### `assert_false <condition>`
Asserts that a condition evaluates to false.
```bash
test__condition_is_false(){
  assert_false "[ 1 -eq 2 ]"
  assert_false "test -f /nonexistent/file"
}
```

### Command Testing

#### `assert "command" "expected_output"`
Asserts that a command produces the expected output.
```bash
test__command_output(){
  assert "echo hello" "hello"
  assert "ls /tmp" "$(ls /tmp)"
}
```

#### `assert_raises "command" [expected_exit_code]`
Asserts that a command exits with the expected code (default: non-zero).
```bash
test__command_exit_code(){
  assert_raises "false" 1
  assert_raises "test -f /nonexistent"  # Expects non-zero exit
}
```

### Manual Test Failure

#### `fail "message"`
Explicitly fails a test with a custom message.
```bash
test__manual_failure(){
  if [ "${USER}" = "root" ]; then
    fail "This test should not be run as root"
  fi
}
```

## Testing Patterns

### Testing Functions with Pipe Input
For functions that accept piped input:
```bash
test__pipe_function(){
  assert_equals "$(echo "input" | my_pipe_function)" "expected_output"
}
```

### Testing Functions with Arguments
```bash
test__function_with_args(){
  assert_equals "$(my_function "arg1" "arg2")" "expected_result"
}
```

### Testing Functions with Both Pipes and Arguments
```bash
test__pipe_and_args(){
  assert_equals "$(echo "piped_input" | my_function "arg1")" "expected_result"
}
```

### Testing Error Conditions
```bash
test__error_handling(){
  assert_raises "my_function_that_should_fail"
  assert_raises "my_function_with_invalid_input 'bad_input'" 1
}
```

## Example Test File

Create a test file (e.g., `tests/my_module.test.sh`):

```bash
#!/usr/bin/env bash

# Test a simple function
test__my_function_basic(){
  assert_equals "$(my_function "hello")" "Hello, hello!"
}

# Test with pipe input
test__my_function_with_pipe(){
  assert_equals "$(echo "world" | my_function)" "Hello, world!"
}

# Test error conditions
test__my_function_error_handling(){
  assert_raises "my_function"  # Should fail with no arguments
}

# Test multiple scenarios
test__my_function_edge_cases(){
  assert_equals "$(my_function "")" "Hello, !"
  assert_equals "$(my_function "test with spaces")" "Hello, test with spaces!"
}
```

## Best Practices

1. **Test Function Names:** Use descriptive names that indicate what's being tested
   ```bash
   test__function_name__scenario_being_tested()
   ```

2. **Test One Thing:** Each test should focus on a single aspect of functionality

3. **Use Descriptive Assertions:** Make it clear what's expected
   ```bash
   # Good
   assert_equals "$(count_lines "file.txt")" "5"
   
   # Less clear
   assert_equals "$(count_lines "file.txt")" "$(echo 5)"
   ```

4. **Test Edge Cases:** Include tests for empty input, special characters, etc.

5. **Group Related Tests:** Keep tests for the same function in the same file

## Reference Files

- **Example Test File:** `tests/sample.test.sh`
- **Test Framework:** `modules/unit_test.sh`
- **Test Runner:** `modules/gt_dev.sh`

## External Documentation

The framework uses [bash_unit](http://www.glassthought.com/notes/wj3ql6dra1i2hw6qyf2tfrk) for test execution.