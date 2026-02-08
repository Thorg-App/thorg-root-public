install_if_missing.ggrep(){
  if [[ "${GGREP_PRESENT}" == "${TRUE:?}" ]]; then
    return 0
  fi

  install_if_missing grep ggrep && {
    export GGREP_PRESENT="${TRUE:?}"
  }
}
export -f install_if_missing.ggrep
