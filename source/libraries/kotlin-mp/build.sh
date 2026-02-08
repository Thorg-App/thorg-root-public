main() {
  source $THORG_ROOT/shell/scripts/_verify_and_set_java_env_variables.sh || throw "Failed to source."

  # [eai2_capture_out] to keep token usage down when agents run these scripts.
  eai2_capture_out ./_verify_no_kotlin_files_in_java_dirs.sh
  eai2_capture_out ./_build_kotlin_mp.sh
}

main "$@" || exit 1

