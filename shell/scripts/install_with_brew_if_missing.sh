install_with_brew_if_missing_MAIN() {
  if [ -z "$1" ]; then
    echo "ERROR: _install_with_brew_if_missing_MAIN: \$1 is empty. Aborting."
    exit 1
  fi

  ## check if command exists, and if it doesnt exist install it.
  if ! command -v "$1" &> /dev/null; then
    echo "Command $1 not found. Installing it with brew."
    brew install "$@"

  else
    echo "[V] '$1' command found"
  fi

  echo ""
}

install_with_brew_if_missing_MAIN "$@"
