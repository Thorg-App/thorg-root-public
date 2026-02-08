thorg(){
  "${THORG_KOTLIN_JVM_ROOT:?}"/thorgCli/thorg_cli.sh "${@}"
}
export -f thorg

thorg.lookup(){
  thorg lookup "${@}"
}
export -f thorg.lookup

thorg.search(){
  thorg search "${@}"
}
export -f thorg.search
