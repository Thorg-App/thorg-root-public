_setup_node(){
  # When we run a script we are running in a subshell and it appears that
  # nvm does not export itself to subshells. So we will re-export it here.
   export NVM_DIR="$([ -z "${XDG_CONFIG_HOME-}" ] && printf %s "${HOME}/.nvm" || printf %s "${XDG_CONFIG_HOME}/nvm")"
   [ -s "$NVM_DIR/nvm.sh" ] && \. "$NVM_DIR/nvm.sh" # This loads nvm

  # Make sure we use compatible versions of Node.js.
  if command -v nvm; then
    nvm use "${THORG_NODE_VERSION:?}" || {
      eai2 nvm install "${THORG_NODE_VERSION:?}"
      eai2 nvm use "${THORG_NODE_VERSION:?}"
      eai2 nvm alias default "${THORG_NODE_VERSION:?}"
    }
  else
    throw "nvm is not properly installed. Refer to [NVM Installation](thorg://notes/p1neum0kjkltgq18trtelwp)"
  fi
}

main() {
  _setup_node
}

main "${@}" || exit 1
