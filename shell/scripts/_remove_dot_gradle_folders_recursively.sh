main() {
  local start_dir="${1:-"${PWD:?}"}"

  find.directories_with_name ".gradle" "${start_dir:?}" | while IFS= read -r gradle_dir; do
    rm -rf "${gradle_dir:?}"
    echo.log "Removed gradle_dir=[${gradle_dir}]"
  done
}

main "${@}" || exit 1
