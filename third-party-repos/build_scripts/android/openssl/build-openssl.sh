set -e

if [[ -z "${THORG_ROOT}" ]]; then
  echo "THORG_ROOT is not set."
  echo "Please set THORG_ROOT to the root of the thorg project. Example:"
  echo "export THORG_ROOT=/usr/local/workplace/thorg-root"
  exit 1
fi

if [[ -z "${COMMON_ANDROID_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/common-android.sh" || exit 1
fi

if [[ -z "${_DOWNLOAD_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/common/download.sh" || exit 1
fi


_build_openssl__prepare_OPENSSL_BUILD_PATH_and_DOWNLOAD_DIR(){
  verify_env_var_set "THORG_ROOT"

  export OPENSSL_BUILD_PATH="${THORG_ROOT}/build/android/openssl"
  clean_dir_if_CLEAN_BUILD_is_true "$OPENSSL_BUILD_PATH"
  mkdir -p "$OPENSSL_BUILD_PATH"

  export DOWNLOAD_DIR="${THORG_ROOT}/build/android/downloads"
  clean_dir_if_CLEAN_BUILD_is_true "$DOWNLOAD_DIR"
  mkdir -p "$DOWNLOAD_DIR"
}

_build_openssl__get_openssl_in_build_path_if_not_there(){
  verify_env_var_set "OPENSSL_VERSION"
  verify_env_var_set "OPENSSL_BUILD_PATH"

  local open_ssl_dir_name="openssl-${OPENSSL_VERSION}"
  local open_ssl_tar_gz_name="openssl-${OPENSSL_VERSION}.tar.gz"

  if ! [ -d "$OPENSSL_BUILD_PATH/${open_ssl_dir_name}" ]; then
    _download__download_with_aria2c_if_not_in_DOWNLOAD_DIR \
      "${open_ssl_tar_gz_name}" \
      "https://www.openssl.org/source/${open_ssl_tar_gz_name}"

    cp "${DOWNLOAD_DIR}/${open_ssl_tar_gz_name}" "${OPENSSL_BUILD_PATH}/${open_ssl_tar_gz_name}"

    cd_announce "$OPENSSL_BUILD_PATH"

    tar -xzf "${open_ssl_tar_gz_name}"
  else
    echo "Skipping download, Directory already exists: $OPENSSL_BUILD_PATH/${open_ssl_dir_name}"
  fi
}

_build_openssl__verify_ANDROID_TARGET_ABI(){
  if [[ -z "${ANDROID_TARGET_ABI}" ]]; then
    echo.green "${FUNCNAME[0]}"
    echo "ANDROID_TARGET_ABI is not set. Exiting."
    echo "Example (prior to running script): export ANDROID_TARGET_ABI=arm64-v8a"
    exit 1
  fi
}

_build_openssl__set_OPENSSL_BUILD_SCRIPTS_ANDROID(){
  export OPENSSL_BUILD_SCRIPTS_ANDROID="${THORG_ROOT}/third-party-repos/build_scripts/android/openssl"
}

_build_openssl__setup_android_NDK(){
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/_androidNDK_setup.sh" || exit 1
}

# Inputs:
#   ANDROID_TARGET_ABI env variable needs to be set.
#     values: armeabi, armeabi-v7a, arm64-v8a, mips, mips64, x86, x86_64
#   ANDROID_API_LEVEL env variable needs to be set.
#     values: 21, 22, 23, 24, 25, 26, 27, 28, 29, 30
#
# Outputs:
#   OPENSSL_OUTPUT_PATH is where the final output will be placed.
build_openssl_MAIN() {
  _start_of_function

  verify_env_var_set "ANDROID_API_LEVEL"
  _build_openssl__verify_ANDROID_TARGET_ABI || exit 1

  _build_openssl__set_OPENSSL_BUILD_SCRIPTS_ANDROID || exit 1

  _build_openssl__prepare_OPENSSL_BUILD_PATH_and_DOWNLOAD_DIR || exit 1

  _build_openssl__setup_android_NDK || exit 1

  export OPENSSL_VERSION=3.0.8
  export OPENSSL_SOURCES_PATH=${OPENSSL_BUILD_PATH}/openssl-${OPENSSL_VERSION}
  export OPENSSL_OUTPUT_PATH="${OPENSSL_BUILD_PATH:?}/openssl-v${OPENSSL_VERSION:?}__targetAbi-${ANDROID_TARGET_ABI:?}__androidApi-${ANDROID_API_LEVEL:?}__ndk-${ANDROID_NDK_VERSION:?}"
  export GCC_VERSION=4.9

  ## if output path directory is not empty then skip build
  if [[ $(ls -A "${OPENSSL_OUTPUT_PATH}") ]]; then
    echo "Directory ${OPENSSL_OUTPUT_PATH} is not empty. Skipping OpenSSL build, for ${ANDROID_TARGET_ABI}"
  else
    echo "Directory ${OPENSSL_OUTPUT_PATH} is empty OR does not exist. Starting OpenSSL build, for ${ANDROID_TARGET_ABI}"

    _build_openssl__get_openssl_in_build_path_if_not_there || exit 1

    cd_announce "$OPENSSL_BUILD_SCRIPTS_ANDROID" || exit 1
    "${OPENSSL_BUILD_SCRIPTS_ANDROID}/_openssl_build.sh" || exit 1
  fi

  echo.green "OPENSSL_OUTPUT_PATH (for androidTargetABI: $ANDROID_TARGET_ABI, android-api: ${ANDROID_API_LEVEL:?}): ${OPENSSL_OUTPUT_PATH}"
  _end_of_function
}

build_openssl_MAIN || exit 1

