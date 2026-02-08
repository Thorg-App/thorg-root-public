# Function: file_path.get_one_level_down_directory
#
# Description:
#   This function extracts and returns the directory one level down from a given
#   partial path within a full path.
#
# Parameters:
#   - full_path: The complete absolute path that contains the partial path.
#   - partial_path: The base path to compare and find the first level directory beneath it.
#
# Returns:
#   - A path string that represents the directory one level down from the partial path within the full path.
#
# Example:
#   full_path="/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/impl/SearchIndexImpl.kt"
#   partial_path="/usr/local/workplace/thorg-root/source/libraries/kotlin-mp"
#   Output: "/usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore"
#
# Throws:
#   - An error if the full path does not contain the partial path
file_path.get_one_level_down_directory() {
  echo.func "${@}"

  local full_path="${1:?Full path required}"
  local partial_path="${2:?Partial path required}"

  # Ensure the full path starts with the partial path
  if [[ "$full_path" != "$partial_path"* ]]; then
      throw "full_path=[${full_path:?}] does not contain the partial_path=[${partial_path:?}]"
  fi

  # Strip the partial path from the full path
  local remaining_path="${full_path#$partial_path}"

  # Split the remaining path and get the first directory
  # local first_dir
  first_dir=$(echo "$remaining_path" | cut -d '/' -f2)

  # Combine the partial path with the first directory
  echo "${partial_path}/${first_dir}"
}
export -f file_path.get_one_level_down_directory
