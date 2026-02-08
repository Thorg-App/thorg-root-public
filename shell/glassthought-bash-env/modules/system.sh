sys.execute_for_mac_or_linux() {
  local MAC_KERNEL_NAME="Darwin"
  local LINUX_KERNEL_NAME="Linux"
  # shellcheck disable=SC2155
  local KERNEL_NAME=$(uname)
  local MAC_INSTRUCTION
  local LINUX_INSTRUCTION

  # This is the index used by getopts in the loop below. If it set to a value other than one by some
  # other process, we may skip some or all flags, so we reset it to 1 before every getopts loop to be safe.
  # http://localhost:7567/notes/08qx90c11k10obg6i53zsch/
  OPTIND=1

  while getopts "m:l:" opt; do
      case $opt in
        m)
          MAC_INSTRUCTION=$OPTARG
          ;;
        l)
          LINUX_INSTRUCTION=$OPTARG
          ;;
        *)
          echo.red "Invalid option: -$OPTARG" >&2
          echo.red "Usage: sys.execute_for_mac_or_linux -m \"MAC_INSTRUCTION\" -l \"LINUX_INSTRUCTION\""
          return 1
          ;;
      esac
    done

  if [ -z "$MAC_INSTRUCTION" ] || [ -z "$LINUX_INSTRUCTION" ]; then
    echo.red "Usage: sys.execute_for_mac_or_linux -m \"MAC_INSTRUCTION\" -l \"LINUX_INSTRUCTION\""
    return 1
  fi

  if [ "$KERNEL_NAME" = "$MAC_KERNEL_NAME" ]; then
    eval "$MAC_INSTRUCTION"
  elif [ "$KERNEL_NAME" = "$LINUX_KERNEL_NAME" ]; then
    eval "$LINUX_INSTRUCTION"
  else
    echo.red "Unknown kernel name: $KERNEL_NAME"
    exit 1
  fi
}

export -f sys.execute_for_mac_or_linux
