if [[ -z "${THIRD_PARTY_BUILD_SCRIPTS_COMMON_SOURCED}" ]]; then
  source "${THORG_ROOT}/third-party-repos/build_scripts/common/common.sh" || exit 1
fi

source "${THORG_ROOT}/third-party-repos/build_scripts/android/common/_android_constants.sh" || exit 1

export COMMON_ANDROID_SH_SOURCED=true
