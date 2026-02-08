main() {

  echo ""
  echo "--------------------------------------------------------------------------------"
  echo "▶️ Starting environment checks..."

  # Check for Bash version 5+
  if [[ "${BASH_VERSINFO[0]}" -lt 5 ]]; then
      echo "Error: This script requires Bash 5.0 or later. You're using ${BASH_VERSION}." >&2
      echo "Current path: $(which bash)" >&2
      exit 1
  else
      echo "Bash version is 5.0 or later. (BASH_VERSINFO[0]=${BASH_VERSINFO[0]})"
  fi

  # JAVA_21_HOME
  if [[ -z "${JAVA_21_HOME:-}" ]]; then
      echo "Error: JAVA_21_HOME environment variable is not set." >&2
      exit 1
  else
     if [[ ! -d "${JAVA_21_HOME}" ]]; then
         echo "Error: JAVA_21_HOME is not a directory. JAVA_21_HOME=[${JAVA_21_HOME:?}]" >&2
         exit 1
     else
         echo "JAVA_21_HOME is set to [${JAVA_21_HOME}]"
     fi
  fi

    # Check if required environment is set up
  if [[ -z "${THORG_ROOT}" ]]; then
      echo "Error: THORG_ROOT environment variable is not set." >&2
      exit 1
  else
      echo "THORG_ROOT is set to [${THORG_ROOT}]"
  fi

  # THORG_KOTLIN_MP_ROOT
  if [[ -z "${THORG_KOTLIN_MP_ROOT}" ]]; then
      echo "Error: THORG_KOTLIN_MP_ROOT environment variable is not set." >&2
      exit 1
  else
      echo "THORG_KOTLIN_MP_ROOT is set to [${THORG_KOTLIN_MP_ROOT}]"
  fi

  # Check if eai2 function is available
  if ! type eai2 >/dev/null 2>&1; then
      echo "Error: 'eai2' function not found. Environment might not be properly sourced." >&2
      exit 1
  else
      echo "Found 'eai2' function."
  fi

  # Check that THORG_VAULT is set
  if [[ -z "${THORG_VAULT}" ]]; then
      echo "Error: THORG_VAULT is not set." >&2
      exit 1
  else
      echo "THORG_VAULT is set to [${THORG_VAULT}]"
  fi

  echo "✅ Finished environment checks."
}

main "${@}" || exit 1
