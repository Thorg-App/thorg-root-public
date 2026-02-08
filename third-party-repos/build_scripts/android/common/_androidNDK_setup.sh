# http://localhost:7567/notes/aowh3lk6la13dqdu846xh7g/
#
# This file currently will focus on downloading the NDK from the web

if [[ -z "${COMMON_ANDROID_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/common-android.sh" || exit 1
fi

if [[ -z "${_DOWNLOAD_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/common/download.sh" || exit 1
fi

_androidNDK__download_ndk_into_DOWNLOAD_DIR_if_not_there(){
  verify_env_var_set "ANDROID_NDK_ZIP_NAME"
  verify_env_var_set "ANDROID_NDK_UNZIPPED_DIR_NAME"

  local ndk_url="https://dl.google.com/android/repository/${ANDROID_NDK_ZIP_NAME}"

  echo "Will use ${ndk_url} to download from if not already on disk."

  _download__download_and_unzip_if_not_in_DOWNLOAD_DIR \
    "${ANDROID_NDK_UNZIPPED_DIR_NAME}" \
    "${ANDROID_NDK_ZIP_NAME}" \
    "${ndk_url}" || exit 1
}
export -f _androidNDK__download_ndk_into_DOWNLOAD_DIR_if_not_there


_androidNDK__setup_android_ndk_MAIN() {
  verify_env_var_set "DOWNLOAD_DIR"

  if [[ -z "${ANDROID_NDK_VERSION}" ]]; then
    echo "ANDROID_NDK_VERSION is not set.  Will use default: ${__ANDROID_NDK_VERSION_DEFAULT}"
    export ANDROID_NDK_VERSION=${__ANDROID_NDK_VERSION_DEFAULT}
  fi

  export ANDROID_NDK_ZIP_NAME="android-ndk-${ANDROID_NDK_VERSION}-darwin-x86_64.zip"
  export ANDROID_NDK_UNZIPPED_DIR_NAME="android-ndk-${ANDROID_NDK_VERSION}"
  export ANDROID_NDK_ROOT=${DOWNLOAD_DIR}/${ANDROID_NDK_UNZIPPED_DIR_NAME}

  _androidNDK__download_ndk_into_DOWNLOAD_DIR_if_not_there || exit 1
}
export -f _androidNDK__setup_android_ndk_MAIN

_androidNDK__setup_android_ndk_MAIN || exit 1
