# Regular grep installed on MACs is outdated etc.. while 'ggrep' name does
# not exist on linux to my understanding, as its already gnu grep by default
# on those systems.
gnu_grep(){
  if is_mac; then
    install_if_missing.ggrep

    ggrep "${@}"
  else
    grep "${@}"
  fi
}
export -f gnu_grep
