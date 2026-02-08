# This is minimal source script which will source the scripts up to and including
# the selection number.
#
# Meaning if you pass 3, it will source all the modules/ shell files that are prefixed
# with a number less than or equal to 3 (0_, 1_, 2_, 3_).
main() {
  local selection_number="${1:?selection_number}"

  if [[ -z "${GT_BASH_ENV}" ]]; then
    echo "GT_BASH_ENV is not set. Set it to point to path of .../glassthought-bash-env directory. Exiting.. "
    exit 1
  fi

  local modules_dir="${GT_BASH_ENV:?}/modules"

  "${GT_BASH_ENV:?}/_minimal_source_in_dir.sh" "${modules_dir}" "${selection_number}" || exit 1
}

main "${@}"
