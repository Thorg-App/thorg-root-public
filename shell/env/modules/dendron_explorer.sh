# cd directory into dendron-explorer, (if it doesnt exist, clone it)
# upon changing directory sync it to the latest if possible.
_dendron-explorer.cd-AND-sync(){
  env.set.GIT_REPOS_if_not_set

  export DENDRON_EXPLORER_ROOT="${GIT_REPOS:?}/dendron-explorer"

  if [[ ! -d "${DENDRON_EXPLORER_ROOT}" ]]
  then
  	echo "Directory ${DENDRON_EXPLORER_ROOT} does not exists. Will attempt to clone it from GitLab."

    cd.GIT_REPOS || return 1

    git clone git@gitlab.com:vintrin/dendron-explorer.git || return 1
  fi

  cd "${DENDRON_EXPLORER_ROOT}" || return 1

  git.is_clean || return 1

  git checkout master || return 1

  git pull || return 1
}

# Pass in optional port if you want to start the server on port 7567
# (to have the linked diagrams go directly to dendron explorer to open
# the diagram in the vscode).
#
# Note if its not built it will build it, However, if older version is
# built and there is an updated source code present there will NOT be a
# automated rebuild with new source code.
dendron-explorer.server-start(){
  _dendron-explorer.cd-AND-sync || return 1

  ./server.sh "${@}" || return 1
}

dendron-explorer.server-start.7567(){
  dendron-explorer.server-start 7567
}

# Show where VSIX VSCode extension file is, this is mentioned in the instruction note.
dendron-explorer.show-vsix-extension-file-path(){
  _dendron-explorer.cd-AND-sync || return 1

  cd "./artifacts/vscode-ext" || return 1

  local last_file_name=$(ls -t | head -n 1)

  echo "--------------------------------------------------------------------------------"
  echo -n "Now manually install the following VSIX file: "
  print.green "$PWD/${last_file_name:?}"
  echo " into your VSCode. Refer to https://www.glassthought.com/notes/rccnh6vnp712zzr3886snot/ for instructions on installing VSIX files."
}
