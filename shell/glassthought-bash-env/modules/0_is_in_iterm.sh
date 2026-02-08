# Function: is_in_iterm
# Purpose: Check if the current terminal session is running in iTerm2.
# Returns: 0 if running in iTerm2; 1 otherwise.
is_in_iterm() {
  # Check for environment variables typically set by iTerm2.
  if [[ -n "${ITERM_SESSION_ID}" ]] || [[ "${TERM_PROGRAM}" == "iTerm.app" ]]; then
    return 0
  else
    return 1
  fi
}
