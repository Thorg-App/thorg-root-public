# Puts basename at provided variable name
#
# Example usage:
# ```
#  put__basename source_basename "${source_file}"
# ```
#
# ### Related:
# - [Name Reference Functions for Performance Improvement](http://www.glassthought.com/notes/stvjhf6wransy3il2qpbibv)
put__basename(){
  local -n _out_basename="${1}"
  [[ -n "${1}" ]] || throw "1: out basename required"

  local path="${2}"
  [[ -n "${2}" ]] || throw "2: path required"

  local suffix="${3:-}"


  # Remove trailing slashes (but keep at least one character)
  while [[ "$path" == */ && ${#path} -gt 1 ]]; do
    path="${path%/}"
  done

  # Remove everything up to and including the last slash
  local base="${path##*/}"

  # If a suffix is provided, remove it (treat suffix as literal string)
  if [ -n "$suffix" ]; then
    # Only remove suffix if base ends with it and base != suffix
    if [[ "$base" == *"$suffix" && "$base" != "$suffix" ]]; then
      base="${base%"$suffix"}"
    fi
  fi

  # Handle edge case of root directory
  [ -z "$base" ] && base="/"

  _out_basename="$base"
}
export -f put__basename