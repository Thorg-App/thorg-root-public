# Builds the extension as a .vsix file (WITHOUT RUNNING TESTS)
#
# https://code.visualstudio.com/api/working-with-extensions/publishing-extension
main() {
  eai2 "${THORG_VSCODE_ROOT:?}"/scripts/_setup_node_js.sh

  cdi "${THORG_VSCODE_ROOT:?}"

  eai2_capture_out npm run gradle:vscePackage
}

main "${@}" || exit 1
