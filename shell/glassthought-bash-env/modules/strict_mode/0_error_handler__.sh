# =============================================================================
# ERR Trap Handler (for set -e and general errors)
# =============================================================================
# This handler is triggered by:
# - Failed commands when set -e is active
# - Explicit ERR signals
# - Command substitutions that fail
#
# Usage in scripts:
#   set -eEuo pipefail
#   trap '__error_handler__ ${?} ${LINENO} "${BASH_COMMAND}" "${BASH_SOURCE[0]}"' ERR
__error_handler__() {
  local exit_code="${1:-1}"
  local line_number="${2:-unknown}"
  local bash_command="${3:-unknown}"
  local script_name="${4:-unknown}"

  # Print error header
  echo.log.red "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
  echo.log.red "❌ BASH ERROR DETECTED"
  echo.log.red "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

  # Process information
  echo.log.red "📍 Process: [\$\$=${$}/$BASHPID]"
  echo.log.red "📂 PWD: [${PWD}]"

  # Error details
  echo.log.red "❗ Exit Code: [${exit_code}]"
  echo.log.red "📝 Failed Command: [${bash_command}]"
  echo.log.red "📄 Script: [${script_name}]"
  echo.log.red "🔢 Line Number: [${line_number}]"

  # Function chain (if function_chain is available)
  if declare -f function_chain &>/dev/null; then
    echo.log.red "🔗 Function Chain: $(function_chain)"
  fi

  echo.log.red "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

  _gt.throw.if_log_error_file_is_there_log_error "BASH ERROR DETECTED: Exit Code=[${exit_code}] Command=[${bash_command}] Script=[${script_name}] Line=[${line_number}]"

  # Exit with the same error code
  exit "${exit_code}"
}
export -f __error_handler__