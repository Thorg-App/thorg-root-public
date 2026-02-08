main() {
  thorg_dev.vs_ext.out_file.tail | jq_unbuffered -c
}

main "${@}" || exit 1
