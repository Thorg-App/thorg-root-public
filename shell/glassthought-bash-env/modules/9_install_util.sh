# install_if_missing: Installs a package if a specific command is not found.
#
# Arguments:
#   $1: package_to_install (Required) - Package name for the installer.
#   $2: command_to_check (Optional) - Command to verify existence. Defaults to $1.
#
# Action:
#   IF `command_to_check` is missing, installs `package_to_install` using
#   `brew`, `dnf`, or `apt-get` (depending on OS and what is available).
#   IF `command_to_check` is installed: does nothing.
install_if_missing(){
  [[ "$1" == *help ]] && {
    gt_print_func_md_doc "${FUNCNAME[0]}"
    return 0
  }

  local what_to_install="${1:?what to install is required.}"
  local what_to_check="${2:-}"

  # -z: returns true when value is empty.
  if [[ -z "${what_to_check}" ]]; then
    what_to_check="${what_to_install}"
  fi

  # Check if what_to_check is missing
  if ! command -v "${what_to_check}" > /dev/null; then
    echo "${what_to_check} is missing. Installing ${what_to_install}..."

    if shell.is_command_defined apt; then
      echo "Found apt. Using apt to install ${what_to_install}..."
      sudo apt install -y "${what_to_install}" || throw "Failed to install: ${what_to_install} with apt."
      return 0
    fi

    if shell.is_command_defined apt-get; then
      echo "Found apt-get. Using apt-get to install ${what_to_install}..."
      sudo apt-get install "${what_to_install}" || throw "Failed to install: ${what_to_install} with apt-get."
      return 0
    fi

    if shell.is_command_defined dnf; then
      echo "Found dnf. Using dnf to install ${what_to_install}..."
      sudo dnf install "${what_to_install}" || throw "Failed to install: ${what_to_install} with dnf."
      return 0
    fi

    if shell.is_command_defined brew; then
      echo "Found brew. Using brew to install ${what_to_install}..."
      brew install "${what_to_install}" || throw "Failed to install: ${what_to_install} with brew."
      return 0
    fi

    throw "Did not find any known installers, while attempting to install=[${what_to_install}] to use=[${what_to_check}]."
  fi
}
export -f install_if_missing

install_if_missing.realpath(){
  install_if_missing coreutils realpath
}
export -f install_if_missing.realpath
