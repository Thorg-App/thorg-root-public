thorg-root.init(){
  local start_dir="${PWD:?}"

  ei2 cd "${THORG_ROOT:?}"
  ./init.sh
  ei2 cd "${start_dir:?}"
}
export -f thorg-root.init
