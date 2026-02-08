# [THORG_ROOT/build.sh](http://localhost:7567/notes/joy6gey3i4bx6f7rfge7wb6)
main() {
  eai2 ./_build_kotlin.sh

  eai2 ./_build_vsc.sh

  echo ""
  echo.green "DONE BUILDING THORG_ROOT"
}

main "${@}" || exit 1
