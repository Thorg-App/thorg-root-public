# apply_in_directory: Like apply, but executes the function in each directory from STDIN.
#
# Usage: echo -e "/path/one\n/path/two" | apply_in_directory [--announce] [--split] some_func [args...]
#
# Each line from STDIN is treated as a directory path. The function is executed
# with that directory as the working directory. The directory path is NOT passed
# as an argument to the function (unlike apply).
apply_in_directory() {
  local start_dir="${PWD:?}"

  # Extract flags meant for apply
  local apply_flags=()
  while [[ "${1:-}" == --* ]]; do
    apply_flags+=("$1")
    shift
  done

  _apply_in_dir_wrapper() {
    local dir="${!#}"
    local args=("${@:1:$#-1}")
    cdi "${dir:?}"
    "${args[@]}"
    cdi "${start_dir:?}"
  }

  apply "${apply_flags[@]}" _apply_in_dir_wrapper "${@}"
}
export -f apply_in_directory