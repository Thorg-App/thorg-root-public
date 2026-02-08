thorg.tools.chrome(){
  if [[ -z "${1}" ]]; then
    echo "NO-OP. Example call:"
    echo "${FUNCNAME[0]} https://www.google.com/"
    return 1
  fi

  if is_mac; then
    open -a 'Google Chrome' "${1}"
  elif is_linux; then
    google-chrome "${1}" &> /dev/null &
  else
    throw "Unsupported OS uname=[$(uname)]"
  fi
}
export -f thorg.tools.chrome


thorg.tools.web_browser(){
  local url="${1:-}"
  # -z: returns true when value is empty.
  if [[ -z "${url:-}" ]]; then
    throw "URL is required"
  fi

  if type _web_browser &> /dev/null; then
    _web_browser "${url:?}"
    return 0
  fi

  thorg.tools.chrome ${url:?}
}
export -f thorg.tools.web_browser