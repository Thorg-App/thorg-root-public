# [Log Path (Dry Violation)](thorg://notes/fnwmrv0bhhlsc0duwy890bi)
export THORG_VS_CODE_LOG_FILE="/tmp/thorg/thorg-vs-code-extension.log"

thorg_dev.vs_ext.out_file.path(){
  echo "${THORG_VS_CODE_LOG_FILE:?}"
}
export -f thorg_dev.vs_ext.out_file.path

thorg_dev.vs_ext.out_file.tail(){
  tail -F "$(thorg_dev.vs_ext.out_file.path)"
}
export -f thorg_dev.vs_ext.out_file.tail

thorg_dev.vs_ext.out_file.tail.jq(){
  tail -F "$(thorg_dev.vs_ext.out_file.path)" | jq_unbuffered -c
}
export -f thorg_dev.vs_ext.out_file.tail.jq


# Clear out the out file of VSCode extension.
thorg_dev.vs_ext.out_file.clear(){
  _thorg_dev.out_file.clear "${THORG_VS_CODE_LOG_FILE:?}"
}

thorg_dev.vs_ext.out_file.cat(){
  # shellcheck disable=SC2002
  cat "$(thorg_dev.vs_ext.out_file.path)"
}
export -f thorg_dev.vs_ext.out_file.cat

