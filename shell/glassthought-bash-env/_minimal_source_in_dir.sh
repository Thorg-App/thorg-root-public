main() {
  local modules_dir="${1:?modules_dir}"
  local selection_number="${2:?selection_number}"

  # Check if modules_dir exists
  if [[ ! -d "${modules_dir}" ]]; then
    echo "Modules directory '${modules_dir}' does not exist. Exiting..."
    exit 1
  fi

  # verify that its a number
  if ! [[ "${selection_number}" =~ ^[0-9]+$ ]]
  then
    echo "Selection number should be a number. Exiting..."
    exit 1
  fi

  # Initialize an array to store the files
  declare -a files_to_source

  # 1) Filter with find
  # 2) Echo the file names you want
  # 3) Sort them
  # 4) Read them back in the SAME shell context
  while IFS= read -r file; do
    files_to_source+=("${file}")
  done < <(
    find "${modules_dir}" -type f -name '[0-9]*_*.sh' ! -name '*test.sh' -print0 |
    while IFS= read -r -d '' raw_file; do
      local base_name number
      base_name=$(basename "${raw_file}")
      number="${base_name%%_*}"

      if [[ "${number}" -le "${selection_number}" ]]; then
        echo "${raw_file}"
      fi
    done | sort -t'_' -k2,2n
  )

  # Now your array is populated in the main shell
  for file in "${files_to_source[@]}"; do
    source "${file}"
  done
}

main "${@}" || exit 1
