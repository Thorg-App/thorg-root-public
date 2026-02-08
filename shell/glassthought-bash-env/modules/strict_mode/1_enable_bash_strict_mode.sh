# =============================================================================
# Usage Instructions
# =============================================================================
#
# To enable error handling in your bash scripts, add this at the top:
#
#   #!/usr/bin/env bash
#   __enable_bash_strict_mode__
#
# This will:
# - Enable set -eEuo pipefail
# - Set up the ERR trap
# =============================================================================

# =============================================================================
# Set Error Flags and ERR Trap
# =============================================================================
# Enable strict error handling and ensure child scripts inherit the handler
#
# Flags explanation:
# - set -e: Exit on any command failure
# - set -E: Inherit ERR trap in functions and subshells
# - set -u: Exit on undefined variable usage
# - set -o pipefail: Exit on any failure in a pipeline
#
# NOTE:
# ⚠️ Strict mode is NOT perfect. It is NOT full proof ⚠️
# But in most cases it's better than nothing and should work as a safety net for scripts.
# [Strict Mode](http://www.glassthought.com/notes/jidsr4wwuyq8lc1111h12tv)
__enable_bash_strict_mode__() {
  args.if_help_display_and_stop "${@}"

  # Enable strict mode
  set -eEuo pipefail

  # Set the ERR trap
  trap '__error_handler__ ${?} ${LINENO} "${BASH_COMMAND}" "${BASH_SOURCE[0]}"' ERR
}
export -f __enable_bash_strict_mode__


