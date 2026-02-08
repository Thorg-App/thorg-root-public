main() {
  eai2 --run-in-script-dir "${THORG_KOTLIN_MP_ROOT}/sanity_check.sh"
  eai2 --run-in-script-dir "${THORG_VSCODE_ROOT}/sanity_check.sh"

  echo_green "THORG_ROOT/sanity_check.sh: All sanity checks passed."
}

main "${@}" || exit 1
