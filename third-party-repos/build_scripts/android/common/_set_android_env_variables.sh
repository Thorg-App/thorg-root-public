
if [[ -z "${COMMON_ANDROID_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/common-android.sh" || exit 1
fi

_set_android_env_variables__VerifyEnvVariablesSet(){
  if [[ -z "${ANDROID_TARGET_ABI}" ]]; then
    echo "ANDROID_TARGET_ABI is not set."
    echo "Example to set:"
    echo_green "export ANDROID_TARGET_ABI=arm64-v8a"
    exit 1
  fi

  if [[ -z "${ANDROID_API_LEVEL}" ]]; then
    echo "ANDROID_API_LEVEL is not set."
    echo "Example to set:"
    echo_green "export ANDROID_API_LEVEL=28"
    exit 1
  fi

  echo_green "ANDROID_TARGET_ABI: ${ANDROID_TARGET_ABI:?}"
  echo_green "ANDROID_API_LEVEL: ${ANDROID_API_LEVEL:?}"
}

_set_android_env_variables_MAIN(){
  _set_android_env_variables__VerifyEnvVariablesSet || exit 1
  verify_env_var_set "ANDROID_API_LEVEL"
  verify_env_var_set "ANDROID_TARGET_ABI"

  # Tracking Task to fill in other architectures: https://thorg-mobile.atlassian.net/browse/TM-24
  if [ "$ANDROID_TARGET_ABI" == "arm64-v8a" ]
  then
    export ANDROID_C_COMPILER_NAME="aarch64-linux-android${ANDROID_API_LEVEL}-clang"
  else
    echo "Unsupported target ABI: ${ANDROID_TARGET_ABI:?}."
    echo "For now only 'arm64-v8a' is supported."
    exit 1
  fi
  export ANDROID_CXX_COMPILER_NAME="${ANDROID_C_COMPILER_NAME}++"
}
export -f _set_android_env_variables_MAIN

_set_android_env_variables_MAIN || exit 1
