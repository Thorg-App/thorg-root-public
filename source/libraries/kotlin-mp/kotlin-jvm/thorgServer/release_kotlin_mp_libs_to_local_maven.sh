main() {
  local start_dir="${PWD:?}"

  eai2 cd "${THORG_KOTLIN_MP_ROOT:?}"
  eai2 ./all_releaseToLocalQuick.sh

  eai2 cd "${start_dir:?}"
  echo.green "Finished releasing local libraries."
}

main "${@}" || exit 1
