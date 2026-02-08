# Change directory or interrupt.
cdi(){
  local dir="${1:-}"
  verify_not_empty "${dir:-}" "dir" </dev/null

  if [[ ! -d "${dir}" ]]; then
  	throw "Directory=[${dir}] does NOT exists."
  fi

  cd "${dir:?}" || {
    throw "Could not cd to ${dir:?}"
  }
}
export -f cdi
