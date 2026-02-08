# 0_0: Must be PURE BASH no dependencies.

# Puts dirname at provided variable name
#
# Example usage:
# ```
#  put__dirname dir_of_source "${source_file}"
# ```
#
# ### Related:
# - [Name Reference Functions for Performance Improvement](http://www.glassthought.com/notes/stvjhf6wransy3il2qpbibv)
put__dirname(){
  local -n _out_dirname="${1:?name of external variable}"
  local path="${2:?path required}"

  # Handle the special case of just "/" or "///" etc.
  if [[ "$path" =~ ^/+$ ]]; then
    _out_dirname="/"
    return 0
  fi

  # Remove all trailing slashes
  while [[ "$path" == */ ]]; do
    path="${path%/}"
  done

  # If path is now empty (was all slashes), return "/"
  if [ -z "$path" ]; then
    _out_dirname="/"
    return 0
  fi

  # Remove everything after and including the last slash
  local dir="${path%/*}"

  # Handle edge cases
  if [ "$path" = "$dir" ]; then
    # No slash found in path (e.g., "file.txt", ".", "..")
    _out_dirname="."
  elif [ -z "$dir" ]; then
    # dir is empty after removing /* (e.g., "/file" becomes "")
    _out_dirname="/"
  else
    # Remove any trailing slashes from the result
    while [[ "$dir" == */ ]]; do
      dir="${dir%/}"
    done
    _out_dirname="$dir"
  fi
}
export -f put__dirname