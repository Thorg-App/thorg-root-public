set -e

if [[ -z "${COMMON_ANDROID_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/common-android.sh" || exit 1
fi

_open_ssl_build__make() {
  _start_of_private_function

  verify_env_var_set "OPENSSL_OUTPUT_PATH"
  verify_env_var_set "OPENSSL_TMP_FOLDER"

  mkdir -p "${OPENSSL_OUTPUT_PATH}" || exit 1
  make && make install
  if [[ "$?" -ne 0 ]]; then
    exit 1
  fi

  rm -rf "${OPENSSL_TMP_FOLDER}"
  rm -rf "${OPENSSL_OUTPUT_PATH:?}/bin"
  rm -rf "${OPENSSL_OUTPUT_PATH}/share"
  rm -rf "${OPENSSL_OUTPUT_PATH}/ssl"
  rm -rf "${OPENSSL_OUTPUT_PATH}"/lib/engines*
  rm -rf "${OPENSSL_OUTPUT_PATH}/lib/pkgconfig"
  rm -rf "${OPENSSL_OUTPUT_PATH}/lib/ossl-modules"

  echo "Build completed! Check output libraries in ${OPENSSL_OUTPUT_PATH}"
}

_openssl_build__configure_for_OPEN_SSL_CONFIGURE_STRING(){
  _start_of_private_function

  verify_env_var_set "OPEN_SSL_CONFIGURE_STRING"
  verify_env_var_set "OPENSSL_TMP_FOLDER"
  verify_env_var_set "ANDROID_API_LEVEL" # Example: 21
  verify_env_var_set "OPENSSL_OUTPUT_PATH"

  cd "${OPENSSL_TMP_FOLDER}" || exit 1

  ./Configure "${OPEN_SSL_CONFIGURE_STRING}" \
  -D__ANDROID_API__="${ANDROID_API_LEVEL}" \
  no-tests \
  --prefix="${OPENSSL_OUTPUT_PATH}" \
  || exit 1
}

_openssl_build__BuildFor_OPEN_SSL_CONFIGURE_STRING(){
  _start_of_private_function

  _openssl_build__configure_for_OPEN_SSL_CONFIGURE_STRING || exit 1

  _open_ssl_build__make || exit 1
}

_openssl_build__Set_OPEN_SSL_CONFIGURE_STRING_using_ANDROID_TARGET_ABI(){
  _start_of_private_function

  verify_env_var_set "ANDROID_TARGET_ABI"

  if [ "$ANDROID_TARGET_ABI" == "armeabi" ]
  then
    export OPEN_SSL_CONFIGURE_STRING="android-arm"
  elif [ "$ANDROID_TARGET_ABI" == "armeabi-v7a" ]
  then
    export OPEN_SSL_CONFIGURE_STRING="android-arm"
  elif [ "$ANDROID_TARGET_ABI" == "arm64-v8a" ]
  then
    export OPEN_SSL_CONFIGURE_STRING="android-arm64"
  elif [ "$ANDROID_TARGET_ABI" == "x86" ]
  then
    export OPEN_SSL_CONFIGURE_STRING="android-x86"
  elif [ "$ANDROID_TARGET_ABI" == "x86_64" ]
  then
    export OPEN_SSL_CONFIGURE_STRING="android-x86_64"
  else
    echo "Unsupported target ABI: $ANDROID_TARGET_ABI"
    exit 1
  fi
}

_openssl_build__SetEnvVariables(){
  _start_of_private_function

  verify_env_var_set "THORG_ROOT"
  verify_env_var_set "ANDROID_TARGET_ABI"

  verify_env_var_set "ANDROID_NDK_ROOT"
  verify_dir_exists "${ANDROID_NDK_ROOT}"

  export OPENSSL_TMP_FOLDER="${THORG_ROOT}/build/android/openssl/tmp/openssl_${ANDROID_TARGET_ABI}"

  PATH=$ANDROID_NDK_ROOT/toolchains/llvm/prebuilt/darwin-x86_64/bin:$PATH

  # Note: in the sample code https://github.com/217heidai/openssl_for_android/blob/master/openssl_build.sh
  # that was building on linux the path contained more paths, but thus far the above appears to be
  # enough to build.
  #
  # The path from the sample found code looked like:
  # PATH=$ANDROID_NDK_ROOT/toolchains/llvm/prebuilt/linux-x86_64/bin:$ANDROID_NDK_ROOT/toolchains/arm-linux-androideabi-4.9/prebuilt/linux-x86_64/bin:$ANDROID_NDK_ROOT/toolchains/aarch64-linux-android-4.9/prebuilt/linux-x86_64/bin:$PATH
}

_openssl_build__CopySources(){
  _start_of_private_function

  verify_env_var_set "OPENSSL_TMP_FOLDER"

  mkdir -p "${OPENSSL_TMP_FOLDER}" || exit 1
  cp -r "${OPENSSL_SOURCES_PATH}"/* "${OPENSSL_TMP_FOLDER}" || exit 1
}

_openssl_build_MAIN(){
  _start_of_function

  verify_env_var_set "OPENSSL_SOURCES_PATH"

  _openssl_build__SetEnvVariables || exit 1

  _openssl_build__CopySources || exit 1

  _openssl_build__Set_OPEN_SSL_CONFIGURE_STRING_using_ANDROID_TARGET_ABI || exit 1
  _openssl_build__BuildFor_OPEN_SSL_CONFIGURE_STRING || exit 1

  _end_of_function
}
_openssl_build_MAIN
