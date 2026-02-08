#!/usr/bin/env bash
__enable_bash_strict_mode__

main() {
  include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh
  
  aws.profile.set "${AWS_PROFILE_TO_USE_TO_PUBLISH_DOC_WEBSITE:?}"

  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/deploy_website/upload_to_s3.sh "${@}"
  eai2 ${PUBLISH_EXTERNAL_SCRIPT_DIR:?}/deploy_website/invalidate_cloudfront.sh "${@}"
}

main "${@}"
