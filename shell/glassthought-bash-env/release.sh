main() {
  ./build.sh || return 1
}

main "${@}" || exit 1
