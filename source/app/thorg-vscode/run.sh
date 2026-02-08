_make_sure_server_jar_is_present(){
  local server_jar="./server/thorgServer.jar"
  [[ -f "${server_jar:?}" ]] || {
    echo.yellow "Did not find [${server_jar:?}] will attempt to copy it..."
    eai2 ./copy_thorg_server_to_vsc.sh
    [[ -f "${server_jar:?}" ]] || throw "File was not found at [${server_jar:?}]"
  }
}

main() {
  # We expect to start with PWD being thorg-vscode.
  #
  # We should NOT be using THORG VSCODE ROOT environment variable to enable
  # [Git Worktree Usage in thorg-vscode](thorg://notes/t77tyy6s3y74h90l2c4p55n)
  local thorg_vscode_root="${PWD:?}"

  eai2_capture_out ./copy_thorg_server_to_vsc.sh

  # If [thorg_vscode.run_sh_ext.pre_run] is defined run it.
  if command -v thorg_vscode.run_sh_ext.pre_run &> /dev/null; then
    eai2 thorg_vscode.run_sh_ext.pre_run "${thorg_vscode_root:?}"
  else
    echo.yellow "thorg_vscode.run_sh_ext.pre_run is not found, skipping [thorg_vscode.run_sh_ext.pre_run] step."
  fi

  eai2 ./compile.sh

  eai2 _make_sure_server_jar_is_present


  # Opens VSCode using the development path of the extension at THORG workspace.
  eai2 code --extensionDevelopmentPath="${thorg_vscode_root:?}" "${THORG_WORKSPACE_DIR:?}"
}

main "${@}" || exit 1
