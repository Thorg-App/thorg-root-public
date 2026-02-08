_run_on_enter_extension_if_defined(){
  # If [thorg_vscode.auto_fix_ext.on_enter] is defined run it.
  if command -v thorg_vscode.auto_fix_ext.on_enter &> /dev/null; then
    eai2 thorg_vscode.auto_fix_ext.on_enter "${thorg_vscode_root:?}"
  else
    echo.yellow "thorg_vscode.auto_fix_ext.on_enter is not found, NOT running [thorg_vscode.auto_fix_ext.on_enter]. Define it in your environment if you want to run some auto fixing commands from your environment."
  fi
}

# [${THORG_VSCODE_ROOT:?}/auto_fix.sh](thorg://notes/3mmq7avf3uc9l1rchdc6r2m)
# 
# @AnchorPoint("anchor_point.6TlMTAeqJxRdflz6zCAfMUup")
main() {
  # We expect to start with PWD being thorg-vscode.
  #
  # We should NOT be using THORG VSCODE ROOT environment variable to enable
  # [Git Worktree Usage in thorg-vscode](thorg://notes/t77tyy6s3y74h90l2c4p55n)
  local thorg_vscode_root="${PWD:?}"

  # Make sure we have clean git repo prior to running this command.
  eai2 git.is_clean

  # Let's run the user's extension command if its defined and commit the results
  # of the users command separately from the standard commands.
  eai2 _run_on_enter_extension_if_defined
  if ! git.is_clean; then
    git add .
    git commit -m "[thorg-vscode/auto_fix.sh]: [$(whoami)/thorg_vscode.auto_fix_ext.on_enter]"
  fi

  # Let's re-check that git is clean since were potentially just doing changes and commits,
  # and then run the standard commands.
  eai2 git.is_clean
  eai2 npm run lint:fix    # [Lint Eslintrc](thorg://notes/h9iqhde7j6tzsiqhc2gyttd)
  eai2 npm run format:fix  # [Prettier](thorg://notes/fd70mnuw0ad4a5qvjwe1bm7)

  # If changes happened due to fix, let's commit them.
  if ! git.is_clean; then
    git add .
    git commit -m "[thorg-vscode/auto_fix.sh]: [npm run lint:fix][npm run format:fix]"
  fi
}

main "${@}" || exit 1
