# File to check common environment configuration mistakes.

# Echo a warning message.
_gt.echo.env_check_warn(){
  local msg="${1:?msg}"

  echo.yellow "GlassThought Environment Check Warning: ${msg}. (note: you need to set these environment variables before you source glass thought environment). If you want to ignore glass thought environment checks: [export I_DONT_CARE_ABOUT_YOUR_GLASSTHOUGHT_ENV_CHECKS=0]" >&2
}

# checking GREP_OPTIONS environment variable.
_gt_environment_checks_perform_GREP_OPTIONS_check(){
    # Reference note:
    # [Using --line-buffered](https://www.glassthought.com/notes/c4wa42jb3e7fn8qbl7354yr/)
    #
    # -z: returns true when value is empty.
    if [[ -z "${GREP_OPTIONS:-}" ]]; then
      _gt.echo.env_check_warn "You do not have GREP_OPTIONS set. If you use 'tail -F | grep | jq' you likely want to set it to '--line-buffered'. Refer to [Using --line-buffered](https://www.glassthought.com/notes/c4wa42jb3e7fn8qbl7354yr/)"
    else
      if [[ "${GREP_OPTIONS}" != *"--line-buffered"* ]]; then
        _gt.echo.env_check_warn "You have GREP_OPTIONS environment set but it does not have '--line-buffered' in it. If you want to use 'tail -F | grep | jq' you likely want to set it to '--line-buffered'. Refer to [Using --line-buffered](https://www.glassthought.com/notes/c4wa42jb3e7fn8qbl7354yr/). Your current value of grep options is: GREP_OPTIONS=[${GREP_OPTIONS}]"
      fi
    fi
}

# Performs all checks.
_gt_environment_checks_perform_checks(){
  _gt_environment_checks_perform_GREP_OPTIONS_check
}

# Performs checks of common environment gotchas.
#
# Set the following to ignore the checks:
# ```
#   export I_DONT_CARE_ABOUT_YOUR_GLASSTHOUGHT_ENV_CHECKS=0
# ```
gt_environment_checks_MAIN(){
  if [[ "${I_DONT_CARE_ABOUT_YOUR_GLASSTHOUGHT_ENV_CHECKS:-}" == "${TRUE:?}" ]]; then
    echo.dim "I_DONT_CARE_ABOUT_YOUR_GLASSTHOUGHT_ENV_CHECKS is set to true. Skipping glass thought environment checks." >&2
  else
    _gt_environment_checks_perform_checks
  fi
}
gt_environment_checks_MAIN
