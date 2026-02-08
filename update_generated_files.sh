main() {
  # This should update the generated files from `thorgDevCli` build.
  cdi ${THORG_KOTLIN_JVM_ROOT:?}/thorgDevCli
  eai2 ./build.sh

  # This should handle the rest of generated files.
  eai2 thorg_dev.post_build.dev_generator.post_build_generator.kt
}

main "${@}" || exit 1
