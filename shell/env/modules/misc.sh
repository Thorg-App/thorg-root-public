copy.announce() {
  if [ $# -eq 0 ]; then
    local toCopy="$(cat)"
  else
    local toCopy="$*"
  fi

  echo "${toCopy}" | pbcopy
  printf "Copied to clipboard: "
  echo.green "${toCopy}"
}
export -f copy.announce

cli.commands.install-command-if-missing() {
  local what_to_install=${1}
  local what_to_check=${2}

  if [[ -z "${what_to_install}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": installs command if missing."
    echo ""
    echo "Accepts 1 or 2 arguments."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} what_to_install_AND_check"
    echo.green "${FUNCNAME[0]} what_to_install what_to_check"
    return 1
  fi

  # -z: returns true when value is empty.
  if [[ -z "${what_to_check}" ]]; then
    what_to_check="${what_to_install}"
  fi

  if ! command -v "${what_to_check:?}" &> /dev/null; then
    echo "Command ${what_to_check} is missing. Attempting to install ${what_to_install}"

    # If brew is found use brew
    if command -v brew &> /dev/null; then
      echo "Found brew. Using brew to install ${what_to_install}"
      brew install "${what_to_install}"
    elif command -v apt-get &> /dev/null; then
      echo "Found apt-get. Using apt-get to install ${what_to_install}"
      sudo apt-get install "${what_to_install}"
    else
      echo "Could not find brew or apt-get. Cannot install ${what_to_install}"
      return 1
    fi
  fi
}
export -f cli.commands.install-command-if-missing

commands.autocomplete.search(){
  cli.commands.install-command-if-missing fzf

  compgen -ac | fzf | copy.announce
}

docker.start() {
  "$THORG_ROOT/shell/scripts/install_with_brew_if_missing.sh" docker --cask
  echo.green "Starting docker desktop. If this is your first time opening, you may have to login with the desktop UI."
  open /Applications/Docker.app
  sleep 5 # give docker console time to open
}
export -f docker.start

th.link-from-id(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Given NOTE-ID. Creates a link primarily to be used within yED diagrams."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} 2k5x0nxigmmpdpsbbmtc3go"
    return 1
  fi

  local link="http://localhost:${THORG_VAULT_PORT}/notes/${1}/"
  copy.announce "${link}"
}
export -f th.link-from-id

gradle.super-clean() {
  "${THORG_ROOT}"/shell/scripts/gradle_super_clean.sh
}
export -f gradle.super-clean

gradle.clean-super() {
  gradle.super-clean
}
export -f gradle.clean-super

asgard.say.shutup(){
  export ASGARD_TURN_OFF_SAY="true"
}

asgard.say(){
  if [[ "${ASGARD_TURN_OFF_SAY}" == "$TRUE_STR" ]]; then
    # If you want to turn off voice commands during builds. Set the value to true.
    #
    # In general I am trying to use voice commands not to be annoying
    # As in not use it within individual build scripts and only use it
    # in larger build scripts like releasing all the packages to local,
    # so that you get some voice signal that the release either succeeded
    # or failed.
    return 0
  fi

  if is_in_docker; then
    echo "[InDocker skipping asgard.say] msg=[$@]" >&2
    return 0
  fi

  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Uses the 'say' command to speak the given text."
    echo ""
    echo "If you want to turn off this to act as NO-OP set 'export ASGARD_TURN_OFF_SAY=true' in your environment."
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} build succeeded"
    return 1
  fi

  echo.log "Voicing out: $@"
  say "$@" &
}
export -f asgard.say


thorg-root.submodules.init-update(){
  eai2 cd "$THORG_ROOT"
  eai2 git submodule init
  eai2 git submodule update
}
export -f thorg-root.submodules.init-update

thorg-root.verify-git-thorg-root-is-clean(){
  cd "$THORG_ROOT" || throw "Failed to cd to $THORG_ROOT"
  git.is_clean || throw "$THORG_ROOT is not clean. We are going to be running commands that for safety reasons require clean comitted repository."
}
export -f thorg-root.verify-git-thorg-root-is-clean
