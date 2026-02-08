# Refer to http://localhost:7567/notes/73hrllkryoqo03pm52tty1o/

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

_build_libgit2_android__install_brew_dependencies() {
  # Might not be needed.
  "$THORG_ROOT"/shell/scripts/install_with_brew_if_missing.sh pkg-config || exit 1
}

# export CLEAN_BUILD=true prior to running the build to force a remake of android toolchain.
build_libgit2_android_MAIN() {
  verify_env_var_set "THIRD_PARTY_BUILD_SCRIPTS_DIR"

  export LIBGIT2_BUILD_SCRIPTS_ANDROID="${THIRD_PARTY_BUILD_SCRIPTS_DIR}/android/libgit2"

  _build_libgit2_android__install_brew_dependencies || exit 1

  # Build OpenSSL (dependency of libgit2).
  source "${THIRD_PARTY_BUILD_SCRIPTS_DIR}/android/common/_set_android_env_variables.sh" || exit 1
  source "${THIRD_PARTY_BUILD_SCRIPTS_DIR}/android/openssl/build-openssl.sh" || exit 1

  # Build libgit2
  export ANDROID_STANDALONE_NDK_ROOT="${ANDROID_NDK_ROOT}"
  source "${LIBGIT2_BUILD_SCRIPTS_ANDROID}/_build_libgit2_for_android.sh" || exit 1
}

build_libgit2_android_MAIN || exit 1
