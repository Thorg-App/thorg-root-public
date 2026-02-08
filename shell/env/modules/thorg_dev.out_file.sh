_thorg_dev.out_file.clear(){
  local out_file="${1:?out_file}"

  eai2 mv "${out_file:?}" "${out_file:?}.moved_at_$(date +"%Y-%m-%dT%H-%M-%S%Z").log"

  touch "${out_file:?}"
}
export -f _thorg_dev.out_file.clear
