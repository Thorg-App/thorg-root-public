#!/usr/bin/env bash
__enable_bash_strict_mode__

main() {
  local repo_root="$(git.repo_root)"
  verify_contains "${repo_root:?}" "thorg-wysiwyg-editor-ts"

  fd . "${repo_root:?}"/ai_input/memory/auto_load \
    | apply realpath \
    | cat.with_file_name \
    > "${repo_root:?}/CLAUDE.md"

}

main "${@}"
