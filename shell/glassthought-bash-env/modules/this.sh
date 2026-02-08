# Note `echo "$(realpath "$0")"` does not work with sourcing scripts.
this.script.absolute_path(){
  install_if_missing.realpath

  echo "$(realpath "$0")"
}
export -f this.script.absolute_path

this.script.dir(){
  echo "$(dirname "$(this.script.absolute_path)")"
}
export -f this.script.dir
