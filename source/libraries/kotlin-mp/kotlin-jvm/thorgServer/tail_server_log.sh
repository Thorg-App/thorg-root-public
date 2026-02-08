main() {
  thorg_dev.server.out_file.tail | jq_unbuffered -c
}

main "${@}" || exit 1
