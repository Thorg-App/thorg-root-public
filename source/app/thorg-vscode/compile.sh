main() {
  # Use [eai2_capture_out] to keep STDOUT clean, (one use case is keeping token usage down)
  eai2_capture_out ./copy_kotlin_js_libs_to_vsc.sh
  eai2_capture_out npm run compile
  echo "Finished successfully [$0]"
  return 0
}

main "${@}" || exit 1
