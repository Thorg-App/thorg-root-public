_gradle_with_global_config() {
  local task_name="test"  # Default task name

  # Parse arguments for the `--test-task-name` flag
  while [[ "$#" -gt 0 ]]; do
    case "$1" in
      --test-task-name)
        task_name="$2"
        shift 2  # Remove the flag and its argument
        ;;
      *)
        # Collect remaining arguments for the COMMAND
        args+=("$1")
        shift
        ;;
    esac
  done

  COMMAND="./gradlew ${args[*]}"
  # Add `-x <task_name>` to exclude tests if tests should be skipped, else run as normal.
  asgard.build.should_skip_tests && COMMAND="$COMMAND -x ${task_name}"
  # [Build Parallelization](thorg://notes/nyref09unowf9wpnfqo4m2r/)
  asgard.build.should_parallelize_build && COMMAND="$COMMAND --parallel"
  echo.green "Running $COMMAND"
  eval "$COMMAND"
}


_main() {
  eai2 _gradle_with_global_config "$@"
}

_main "$@"
