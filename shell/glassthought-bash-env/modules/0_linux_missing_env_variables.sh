main() {
  if [[ -z "${USER:-}" ]]; then
    # USER is not POSIX compliant, is missing on at least some Linux distros,
    # discovered when running in a Docker container.
    export USER=$(id -un)
  fi
}
main

