main() {
  eai2 ./clean.sh
  eai2 ./build.sh
}

main "${@}" || exit 1

