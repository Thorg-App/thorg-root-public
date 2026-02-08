dir.verify_exists(){
  local dir_arg1="${1:?dir.verify_exists: Error: Missing dir path argument.}"

  if [[ ! -d "${dir_arg1:?}" ]]; then
    throw "Directory ${dir_arg1} does NOT exists."
  fi
}
export -f dir.verify_exists

directory.zip(){
  local dir_path="${1:?Please provide the directory path}"
  local zip_name="${2:?Please provide the desired zip file name}"

  [ -d "$dir_path" ] || throw "Directory $dir_path does not exist."
  [ -f "$zip_name" ] && throw "File $zip_name already exists."

  zip -r "$zip_name" "$dir_path" || {
    throw "Failed to zip directory $dir_path into $zip_name."
  }

  echo.dim "Directory $dir_path has been successfully zipped into $zip_name." >&2
  echo "$PWD/$zip_name"
}
export -f directory.zip