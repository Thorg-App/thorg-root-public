brew_install_if_missing() {
  {
      if [[ -z "${1:-}" ]]; then
        gt_print_func_md_doc "${FUNCNAME[0]}"
        return 1
      fi

      is_verbose && echo_error_dim "brew_install_if_missing: $1"

      local WhatToInstall="$1"
      local WhatToCheck="${2:-}"

      # -z: returns true when value is empty.
      if [[ -z "${WhatToCheck}" ]]; then
        WhatToCheck="${WhatToInstall}"
      fi

      if ! type brew &> /dev/null; then
        throw "BREW is missing cannot install with brew."
      fi

      # Check if WhatToCheck is missing
      if ! command -v "${WhatToCheck}" > /dev/null; then
        echo "${WhatToCheck} is missing. Installing ${WhatToInstall}..."
        brew install "${WhatToInstall}" || return 1
      else
        is_verbose && echo_error_dim "  ${WhatToCheck} is already installed. Skipping installation."
      fi
  } >&2
}
export -f brew_install_if_missing
