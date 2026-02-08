# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

This is a **foundational bash environment library** providing core shell utilities, error handling, execution wrappers, and helper functions. This library is sourced by the parent environments and used as a building block for larger bash environments.

## Installation & Usage

### Required Environment Variables
- `GT_BASH_ENV` - Path to this directory (glassthought-bash-env2)

### Sourcing
```bash
source ${GT_BASH_ENV:?}/glassthought-env.sh
```

This sources all modules from `modules/` directory (excluding test files).

## Core Components

### Module System (`modules/`)
All bash functions are organized in numbered and categorized module files:
- `0_*.sh` - Foundation: env variables, date, install functions
- `1_*.sh` - Error handling: throw, interrupt, print utilities
- `2_*.sh` - Core utilities: shell, clipboard, GNU wrappers, help system
- `3_*.sh` - Navigation: cd helpers
- `5_*.sh` - Input/output: CLI input, git utilities
- `9_*.sh` - Execution: execute wrappers, includes, install utilities
- Named modules: `file.sh`, `str.sh`, `jq.sh`, `grep.sh`, etc.

### Key Design Patterns

**Function Naming:**
- Periods (`.`) for namespace: `gt.example_using_help`
- Underscores (`_`) within namespace: `file.execute.announce`

**Error Handling:**
- `throw "message"` - Interrupt with error (never use `return 1`/`exit 1` in functions)
- `${var:?error message}` - Validate required parameters

**Execution Wrappers:**
- `eai command` - **e**xecute **a**nnounce or **i**nterrupt (displays command, interrupts on failure)
- `ei command` - **e**xecute or **i**nterrupt (silent output, interrupts on failure)
- `esi command` - **e**xecute **s**ilent or **i**nterrupt (completely silent unless error)

These wrappers allow safe command execution that halts processes on failure without exiting the shell.

**Pipe-Friendly Design:**
- Main output goes to STDOUT (for piping)
- Logging goes to STDERR via `echo.log`
- Errors use `throw`

**Control Flow:**
- Set `_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}` to make `throw` exit instead of interrupt (useful for **unit tests** and CI/CD)

## Writing Tests

### Test Framework
Uses [bash_unit](https://github.com/TypedDevs/bashunit) framework.

### Test Requirements
- All test functions **MUST** start with `test__` prefix
- All test files **MUST** end with `.test.sh` suffix
- Tests located in `tests/<<function_under_test>>` directory
- **IMPORTANT:** Set this at top of test files:
  ```bash
  export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}
  ```
  This allows `throw` to work in tests by exiting instead of interrupting.

### Available Assertions
- `assert_equals "expected" "actual"` - Assert two values are equal
- `assert_not_equals "expected" "actual"` - Assert two values are not equal
- `assert_matches "pattern" "actual"` - Assert value matches regex pattern
- `assert_not_matches "pattern" "actual"` - Assert value does not match regex pattern
- `assert_fail "command"` / `assert_fails "command"` - Assert command fails (non-zero exit)
- `assert_status_code "expected_code" "command"` - Assert command exits with specific code
- `assert_within_delta "expected" "actual" "delta"` - Assert numeric values within delta
- `assert_no_diff "expected" "actual"` - Assert no difference between strings/files
- `fail "message"` - Explicitly fail with message

### Running Tests
```bash
./build.sh                                      # Runs all tests as part of build
gt_dev.run_all_bash_unit_tests_on_glassthought_bash_env  # Run tests directly
```

### Example Test (Failure Case)
```bash
export _GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY=${TRUE:?}

test__some_function__invalid_input(){
  # Subshell captures exit code from 'throw' without killing test process
  (some.function "")
  local exit_code=$?

  assert_equals "1" "${exit_code}"
}
```

## Adding New Functions

### Function Template
```bash
my.new.function(){
  local required_param="${1}"
  [[ -n "${1}" ]] || throw "1: required_param"
  
  local optional_param="${2:-default_value}"
  
  # Function implementation
  echo "Main output to stdout"
  echo.log "Auxiliary info to stderr"

  [[ -z "${required_param}" ]] && throw "required_param cannot be empty"
}
export -f my.new.function
```

## Important Conventions

**Public/Private Functions**
- private functions start with `_`/`__`
- public functions start with a letter.

**Bash Script Requirements:**
- Always use `#!/usr/bin/env bash` shebang
- Quote all variables: `"${var:?}"`
- Use `local` for function variables
- Prefer `gnu_sed`, `gnu_awk` over native commands (cross-platform)

**Function Requirements:**
- Make output pipeable (main output → STDOUT)
- Use `throw` instead of `return 1`/`exit 1`
- Validate required params with `throw` on next line
  ```bash
    local required_param="${1}"
    [[ -n "${1}" ]] || throw "1: required_param"
  ```
- Avoid arrays/maps in exported functions

**Execution Best Practices:**
- Use `eai` when you want to see command output and halt on failure
- Use `ei` when capturing output: `result=$(ei my.command)`
- Use `esi` for silent execution that only shows errors
- For non-simple strings with special chars, use `throw` directly instead of wrapping in `eai`

## Development Workflow

1. Add new functions to appropriate module in `modules/`
2. Follow naming conventions (periods for namespaces)
3. Add `--help` support via `gt.if_help_display_doc_and_stop`
4. Create help documentation in `help/<function_name>.md`
5. Write tests in `tests/` with `test__` prefix
6. Run `./build.sh` to verify tests pass

## Key Environment Variables

**Execution Control:**
- `_GT_INTERRUPT__NO_INTERRUPT__EXIT_ONLY` - Set to `${TRUE:?}` for exit-only mode (no interrupt)

## Relationship to Parent Environment

This library is a **dependency** of the parent environments. When working here, ensure changes maintain backward compatibility with parent environments: DO NOT DELETE PUBLIC FUNCTIONS.