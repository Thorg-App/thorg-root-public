main() {
  # local dest="/usr/local/bin/thorg-handler.sh"
  local source="${THORG_ROOT:?}/source/poc/thorg_url/impl/core/thorg-handler.sh"
  local dest="$HOME/.thorg/bin/thorg-handler.sh"
  local dest_dir
  dest_dir="$(dirname "${dest:?}")"
  mkdir -p "${dest_dir:?}"

  cp "${source:?}" "${dest:?}"
  chmod +x "${dest:?}"
}

main "${@}" || exit 1
