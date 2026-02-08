nvm_source_nvm_sh_MAIN(){
  export NVM_DIR="$HOME/.nvm"

  # -s exists and is not empty.
  if [ -s "$NVM_DIR/nvm.sh" ]; then
    source "$NVM_DIR/nvm.sh"
  else
    throw "Did not find nvm.sh at [$NVM_DIR/nvm.sh]. Please install nvm first."
  fi
}

if [[ "${_THORG_DONT_AUTO_SOURCE_NVM:-}" == "${TRUE:?}" ]]; then
  echo.log "_THORG_DONT_AUTO_SOURCE_NVM is true. Skipping nvm_source_nvm_dir_MAIN"
else
  nvm_source_nvm_sh_MAIN
fi
