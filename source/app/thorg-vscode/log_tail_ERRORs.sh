main() {
  thorg_dev.vs_ext.out_file.tail | grep -E "ERROR|FATAL"
}

main "${@}" || exit 1
