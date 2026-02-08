main() {
  # We will perform the build and test at this stage.
  # The packaging testing will be done in release.
  cdi "${THORG_VSCODE_ROOT:?}"
  eai2 ./build.sh
  eai2 npm run test_WithoutVSC_WithoutLoad
}

main "${@}" || exit 1
