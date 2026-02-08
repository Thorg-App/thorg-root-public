#!/usr/bin/env bash
__enable_bash_strict_mode__

include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh

main() {
  args.throw.if_unknown_flags "--by-pass-validation" "${@}"

  eai2 ${THORG_ROOT:?}/shell/scripts/publish_external/_git_sync_thorg_vault.sh

  # Flags:
  # --by-pass-validation: When provided, returns 0 even if validation fails.
  thorg_dev.vault.prepare_external_hierarchy_for_publish.kt "${@}" || {
    throw "Failed to prepare external hierarchy for publish. Run with [--by-pass-validation] to skip validation errors."
  }

  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/build_website/build_website.sh

  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/deploy_website/deploy.sh

  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/public-repo/update_public_notes_git_repo.sh
  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/public-repo/update_llm_context_git_repo.sh

  echo.green "COMPLETED FULL PUBLISH OF EXTERNAL NOTES SUCCESSFULLY."
}

main "${@}"
