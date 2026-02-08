main() {
  # Use [eai2_capture_out] to keep STDOUT clean, (one use case is keeping token usage down)
  eai2_capture_out npm run test
}

main "${@}" || exit 1
