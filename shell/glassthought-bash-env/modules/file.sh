# Returns 0 if regex (case insensitive) is found in file, 1 otherwise.
#
# Throws an error if the file does not exist.
file.contains_regex_ignore_case(){
  local file="${1:?}"
  local grep_input="${2:?}"

  if [[ ! -f "${file}" ]]
  then
  	throw "File ${file} does NOT exists."
  fi

  # Use grep with -m 1 to stop after the first match
  gnu_grep -E --quiet --ignore-case -m 1 "${grep_input}" "${file:?}"
}
export -f file.contains_regex_ignore_case

# Given a pipe of file paths (one per line), filter out the files that do
# not contain the specified string.
#
# Meaning if file does contain given regex its path will be echoed.
# If it does not the path will NOT be echoed.
filter.file.contents_contain(){
  local grep_input="${1:?}"

  if [ -t 0 ]; then
    throw__must_be_called_from_pipe
  else
    while IFS= read -r line; do
      local file="${line:?}"
      # shellcheck disable=SC2002
      if file.contains_regex_ignore_case "${file:?}" "${grep_input:?}"; then
        echo "${file:?}"
      fi
    done
  fi
}
export -f filter.file.contents_contain


# Assuming echo.func, echo.log, and throw are defined in the environment
# as described in the provided guidelines.

# @description Creates an empty file if it doesn't exist, or updates the
#              access and modification timestamps of an existing file.
# @arg $1 file_path: The path to the file to touch. (Required)
# @example file.touch "/path/to/my/new_or_existing_file.txt"
file.touch() {
  # Log function entry and arguments using echo.func
  echo.func "${@}"

  # Check for the correct number of arguments
  if [[ "$#" -ne 1 ]]; then
    throw "Usage: file.touch <file_path>. Expected 1 argument, got $#."
  fi

  # Assign the file path argument to a local variable, ensuring it's provided
  local file_path="${1:?File path argument is required}"

  # Attempt to touch the file. Use || { throw ... } for error handling.
  # Ensure the variable is quoted to handle spaces or special characters.
  touch "${file_path}" || {
    throw "Failed to touch file: ${file_path}"
  }

  # Log successful operation using echo.log (goes to STDERR)
  echo.log "Successfully touched file: ${file_path}"
}

# Export the function to make it available in subshells
export -f file.touch

file.contains(){
  install_if_missing ripgrep rg

  local file="${1:?file}"

  [[ -f "${file}" ]] || throw "File ${file} does NOT exists."

  local grep_input="${2:?grep_input}"
  if [[ -z "${grep_input}" ]]; then
    throw "grep_input is required"
  fi

  # use 'rg' to figure out if the file contains the string
  if rg --quiet "${grep_input}" "${file}"; then
    return 0  # found - success
  else
    return 1  # not found - failure
  fi
}
export -f file.contains

# Clears the content of a regular file, making it zero-byte.
# Throws an error if the path is a directory.
# Does nothing if the path does not exist or is not a regular file (and not a directory).
#
# Usage: file.clear <file_path>
file.clear(){
  # Log function entry and arguments according to guidelines
  echo.func "${@}"

  # Ensure file path is provided, assign to local variable, quote properly
  local file_path="${1:?File path is required}"

  # First, check if the path exists and is a directory. If so, throw error.
  if [ -d "$file_path" ]; then
    throw "Path is a directory, cannot clear: [${file_path}]"
  fi

  # Next, check if it's a regular file. If yes, clear it.
  if [ -f "$file_path" ]; then
    # Use :> redirection to truncate the file to zero bytes.
    : > "$file_path" || {
        # Add error handling using the provided 'throw' function if truncation fails
        throw "Failed to clear file: ${file_path}"
    }
    # Log success to STDERR
    echo.log "Successfully cleared existing file=[${file_path}]"
    return 0 # Explicitly return success
  fi

  # If we've reached this point, the path is neither a directory nor a regular file.
  # Check if it exists at all to provide a slightly more specific log message.
  if [ -e "$file_path" ]; then
    # It exists, but is not a regular file or directory (e.g., symlink, socket, pipe)
    echo.log "Path exists but is not a regular file, skipping clear: [${file_path}]"
  else
    # It doesn't exist
    echo.log "Path does not exist, skipping clear: [${file_path}]"
  fi

  # Return success because we skipped clearing as implicitly requested for non-files/non-existent paths.
  return 0
}
export -f file.clear
