# Tails server logs filters to info and above.
main() {
  thorg_dev.server.out_file.tail | jq_unbuffered -c 'select(.level | test("INFO|WARN|ERROR|FATAL"))'
}

main "${@}" || exit 1
