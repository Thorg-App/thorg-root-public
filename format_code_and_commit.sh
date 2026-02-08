main() {
  local start_dir="${PWD:?}"
  cdi "${THORG_ROOT:?}"

  eai2 git.is_clean
  eai2 ./format_code.sh

  eai2 git add .
  # [[SKIP_CI]](thorg://notes/crtb66srskb6d9zpk79xauq)
  eai2 git commit -m "[SKIP_CI][Script][Formatted-Code][Validated that repo was clean prior to formatting]"

  cdi "${start_dir:?}"
}

main "${@}" || exit 1
