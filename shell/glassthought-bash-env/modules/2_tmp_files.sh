make_tmp_file() {
  local extension="${1:-txt}" # Ensure extension is provided
  local prefix="${2:-}" # Optional prefix for the filename

  mkdir -p "${GT__MISC_TMP_FILES:?}"

  local tmp_file="${GT__MISC_TMP_FILES:?}/${prefix:-}${RANDOM:?}${RANDOM:?}${RANDOM:?}${RANDOM:?}${RANDOM:?}.${extension:?}"

  if [[ -f "${tmp_file}" ]]; then
  	throw "File [${tmp_file}] already exists."
  fi

  echo "${tmp_file:?}"
}
export -f make_tmp_file