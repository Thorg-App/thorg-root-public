if [[ -z "${THIRD_PARTY_BUILD_SCRIPTS_COMMON_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/common/common.sh" || exit 1
fi

_download__use_aria2c_to_download_in_DOWNLOAD_DIR(){
  verify_env_var_set "DOWNLOAD_DIR"

  cd_announce "$DOWNLOAD_DIR" || exit 1

  # brew install aria2 if not there
  aria2c --version || brew install aria2

  aria2c "${1}" || exit 1
}
export -f _download__use_aria2c_to_download_in_DOWNLOAD_DIR

_download__download_and_unzip_if_not_in_DOWNLOAD_DIR(){
  verify_env_var_set "DOWNLOAD_DIR"

  if [[ -z "${1}" ]]; then
    echo "First argument is the name of unzipped dir."
    exit 1
  fi
  local unzipped_dir_name="${1}"

  if [[ -z "${2}" ]]; then
    echo "Second argument is the name of the zip file."
    exit 1
  fi
  local zip_file_name="${2}"

  if [[ -z "${3}" ]]; then
    echo "Third argument is the url to download, if its not there already."
    exit 1
  fi
  local url_to_download="${3}"

  if ! [ -d "$DOWNLOAD_DIR/${unzipped_dir_name}" ]; then
    _download__download_with_aria2c_if_not_in_DOWNLOAD_DIR \
      "${zip_file_name}" \
      "${url_to_download}" || exit 1

    cd_announce "$DOWNLOAD_DIR" || exit 1

    A | unzip "${zip_file_name}" || exit 1
  else
    echo "Skipping download, Directory already exists: $DOWNLOAD_DIR/${unzipped_dir_name}"
  fi
}
export -f _download__download_and_unzip_if_not_in_DOWNLOAD_DIR

_download__download_with_aria2c_if_not_in_DOWNLOAD_DIR(){
  verify_env_var_set "DOWNLOAD_DIR"

  if [[ -z "${1}" ]]; then
    echo "First argument name of file to download."
    exit 1
  fi

  if [[ -z "${2}" ]]; then
    echo "Second argument is url to download"
    exit 1
  fi

  cd "$DOWNLOAD_DIR" || exit 1

  if ! [ -f "$DOWNLOAD_DIR/${1}" ]; then
    echo "Did not find file: $DOWNLOAD_DIR/${1}.  Will download from: ${2}"
    
    _download__use_aria2c_to_download_in_DOWNLOAD_DIR "${2}" || exit 1
  else
    echo "Skipping download, File already exists: $DOWNLOAD_DIR/${1}"
  fi
}
export -f _download__download_with_aria2c_if_not_in_DOWNLOAD_DIR

# Last line
export _DOWNLOAD_SH_SOURCED=true
