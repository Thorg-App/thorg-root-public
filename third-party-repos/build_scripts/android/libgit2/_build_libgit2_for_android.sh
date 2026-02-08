if [[ -z "${COMMON_ANDROID_SH_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/common-android.sh" || exit 1
fi

# Example env variable to clean libgit2 files prior to build:
# export CLEAN_BUILD_LIBGIT2_OUT=true
_build_libgit2__clean_LIBGIT2_BUILD_DIR_if_needed(){
  verify_env_var_set "LIBGIT2_BUILD_DIR"

  if [[ "${CLEAN_BUILD}" == "true" || "${CLEAN_BUILD_LIBGIT2_OUT}" == "true" ]]; then
    echo_yellow "Cleaning build directory: $LIBGIT2_BUILD_DIR"
    echo "CLEAN_BUILD=$CLEAN_BUILD"
    echo "CLEAN_BUILD_LIBGIT2_OUT=$CLEAN_BUILD_LIBGIT2_OUT"
    rm -rf "$LIBGIT2_BUILD_DIR"
  else
    echo "Not cleaning build directory: $LIBGIT2_BUILD_DIR"
  fi
}
_build_libgit2__set_LIBGIT2_BUILD_DIR(){
  verify_env_var_set "THORG_ROOT"
  verify_env_var_set "ANDROID_TARGET_ABI"
  verify_env_var_set "ANDROID_API_LEVEL"

  # Create and change to build directory.
  export LIBGIT2_BUILD_DIR="$THORG_ROOT/build/android/libgit2/${ANDROID_TARGET_ABI:?}/${ANDROID_API_LEVEL:?}"
}

_build_libgit2__cd_LIBGIT2_BUILD_DIR(){
  _build_libgit2__clean_LIBGIT2_BUILD_DIR_if_needed || exit 1

  mkdir -p "$LIBGIT2_BUILD_DIR" || exit 1
  cd_announce "$LIBGIT2_BUILD_DIR" || exit 1
}

# This is workaround function.
#
# Adds '#define inline __inline__' to swab.h file if the define is not already there.
#
# More info in: http://localhost:7567/notes/063itudj2ekvxtjncv5uh2j/
#
# This is a workaround for a compile issue of libgit2 of:
# --------------------------------------------------------------------------------
#   In file included from /usr/local/workplace/thorg-root/build/android/openssl/android-ndk-r21/toolchains/llvm/prebuilt/darwin-x86_64/bin/../sysroot/usr/include/linux/byteorder/little_endian.h:28:
# /usr/local/workplace/thorg-root/build/android/openssl/android-ndk-r21/toolchains/llvm/prebuilt/darwin-x86_64/bin/../sysroot/usr/include/linux/swab.h:39:8: error: unknown type name 'inline'
# static inline __attribute__((__const__)) __u32 __fswahw32(__u32 val) {
#       ^
# /usr/local/workplace/thorg-root/build/android/openssl/android-ndk-r21/toolchains/llvm/prebuilt/darwin-x86_64/bin/../sysroot/usr/include/linux/swab.h:39:47: error: expected ';' after top level declarator
#static inline __attribute__((__const__)) __u32 __fswahw32(__u32 val) {
#                                              ^
# 2 errors generated.
# make[2]: *** [src/libgit2/CMakeFiles/libgit2.dir/annotated_commit.c.o] Error 1
# make[1]: *** [src/libgit2/CMakeFiles/libgit2.dir/all] Error 2
# make: *** [all] Error 2
# --------------------------------------------------------------------------------
#
# Feel free to remove this step and try another way to get libgit2 to compile.
_build_libgit2__compileWorkAround_AddDefineInlineIfNotThereInSwabHeader() {

  verify_env_var_set "ANDROID_NDK_ROOT"

  export _SWAB_H_FILE_PATH="${ANDROID_NDK_ROOT}/toolchains/llvm/prebuilt/darwin-x86_64/sysroot/usr/include/linux/swab.h"

  verify_file_exists "${_SWAB_H_FILE_PATH}"

  if grep -q "#define inline __inline__" "$_SWAB_H_FILE_PATH"; then
    echo "The file already contains the required define. '#define inline __inline__'"
  else
    local seconds_since_epoch=$(date +%s)
    local tmp_file="/tmp/${FUNCNAME[0]}_swab.h"
    local backup_file_location="/tmp/$(basename ${_SWAB_H_FILE_PATH})_${seconds_since_epoch}.h"

    # ------------------------------------------------------------------------------
    echo "// Work around #define placed here by function=${FUNCNAME[0]}" > "${tmp_file}" || exit 1
    echo "#define inline __inline__" >> "${tmp_file}" || exit 1
    echo "" >> "${tmp_file}" || exit 1
    cat "${_SWAB_H_FILE_PATH}" >> "${tmp_file}" || exit 1
    echo "Added the required define. '#define inline __inline__' to tmp file=$tmp_file"

    # MV original file to a backup location.
    mv "${_SWAB_H_FILE_PATH}" "${backup_file_location}" || exit 1
    echo "Moved original file=${_SWAB_H_FILE_PATH} to backup location: ${backup_file_location}"

    # Move the tmp file to the original location.
    mv "${tmp_file}" "${_SWAB_H_FILE_PATH}" || exit 1
    echo "Moved tmp file=${tmp_file} to original location: ${_SWAB_H_FILE_PATH}"

    echo "The required define has been added to the file."
  fi
}

_build_libgit2__run_cmake(){
  _start_of_function

  verify_env_var_set "ANDROID_STANDALONE_NDK_ROOT"
  verify_env_var_set "ANDROID_C_COMPILER_NAME"
  verify_env_var_set "ANDROID_CXX_COMPILER_NAME"

  echo "ANDROID_STANDALONE_NDK_ROOT=$ANDROID_STANDALONE_NDK_ROOT"

  # Note: these are MAC OS specific compiler paths.
  export C_COMPILER_PATH_ANDROID="${ANDROID_STANDALONE_NDK_ROOT}/toolchains/llvm/prebuilt/darwin-x86_64/bin/${ANDROID_C_COMPILER_NAME}"
  verify_file_exists "$C_COMPILER_PATH_ANDROID"
  export CXX_COMPILER_PATH_ANDROID="${ANDROID_STANDALONE_NDK_ROOT}/toolchains/llvm/prebuilt/darwin-x86_64/bin/${ANDROID_CXX_COMPILER_NAME}"
  verify_file_exists "$CXX_COMPILER_PATH_ANDROID"

  export CMAKE_FIND_ROOT_PATH_ENV="${ANDROID_STANDALONE_NDK_ROOT}/toolchains/llvm/prebuilt/darwin-x86_64"

  verify_dir_exists "$CMAKE_FIND_ROOT_PATH_ENV"
  verify_file_exists "/usr/local/bin/pkg-config" || exit 1
  verify_file_exists "$OPENSSL_OUTPUT_PATH/lib/libcrypto.so" || exit 1
  verify_file_exists "$OPENSSL_OUTPUT_PATH/lib/libssl.so" || exit 1
  verify_dir_exists "$OPENSSL_OUTPUT_PATH/include" || exit 1

  local pkg_info_path=$(get_command_path "pkg-config")

  export OPENSSL_INCLUDE_DIR="$OPENSSL_OUTPUT_PATH/include"
  echo "OPENSSL_INCLUDE_DIR=$OPENSSL_INCLUDE_DIR"

  _build_libgit2__compileWorkAround_AddDefineInlineIfNotThereInSwabHeader

  # Basing this part from https://tinyurl.com/3zer3zww
  cmake "${THORG_ROOT:?}/third-party-repos/libgit2" \
  -DCMAKE_TOOLCHAIN_FILE="${LIBGIT2_BUILD_SCRIPTS_ANDROID:?}/libgit2_android_toolchain.cmake" \
  -DPKG_CONFIG_EXECUTABLE="${pkg_info_path:?}" \
  -DUSE_HTTPS=OpenSSL \
  -DOPENSSL_ROOT_DIR="${OPENSSL_OUTPUT_PATH:?}" \
  -DOPENSSL_LIBRARIES="${OPENSSL_OUTPUT_PATH:?}" \
  -DOPENSSL_INCLUDE_DIR="${OPENSSL_INCLUDE_DIR:?}" \
  -DOPENSSL_CRYPTO_LIBRARY="${OPENSSL_OUTPUT_PATH:?}/lib/libcrypto.a" \
  -DOPENSSL_SSL_LIBRARY="${OPENSSL_OUTPUT_PATH:?}/lib/libssl.a" \
  -DBUILD_SHARED_LIBS=OFF \
  || exit 1
}

_build_libgit2__run_make(){
  make || exit 1
}

_build_libgit2_for_android_MAIN() {
  verify_env_var_set "OPENSSL_OUTPUT_PATH"

  echo "Building libgit2 with cmake."

  _build_libgit2__set_LIBGIT2_BUILD_DIR || exit 1
  _build_libgit2__cd_LIBGIT2_BUILD_DIR || exit 1

  if [[ -f "${LIBGIT2_BUILD_DIR}/libgit2.a" ]]
  then
  	echo_green "Skipping libgit2 build: File ${LIBGIT2_BUILD_DIR}/libgit2.a already exists."
    return 0
  fi

  _build_libgit2__run_cmake || exit 1
  _build_libgit2__run_make || exit 1


  echo "Done with libgit2 cmake."
  echo ""
}

_build_libgit2_for_android_MAIN || exit 1
