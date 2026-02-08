main() {
  thorg_dev.vs_ext.out_file.cat | jq -c
}

main "${@}" || exit 1
