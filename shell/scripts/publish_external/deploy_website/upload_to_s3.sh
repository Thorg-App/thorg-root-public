#!/usr/bin/env bash
__enable_bash_strict_mode__

# Publish Dendron website to S3 and optionally invalidate CloudFront
# Prerequisites:
#   - Website must be built first (run build_website.sh)
#   - AWS CLI must be installed and configured

include ${THORG_ROOT:?}/shell/scripts/publish_external/common/env_variables.sh


validate_website_directory_exists() {
  echo.func "${@}"

  if [[ ! -d "${WEBSITE_DIR}" ]]; then
    echo "ERROR: Docs directory not found at [${WEBSITE_DIR}]"
    echo "Run build_website_for_dir_dendron_notes_external.sh first"
    return 1
  fi

  if [[ ! -f "${WEBSITE_DIR}/index.html" ]]; then
    echo "ERROR: index.html not found in [${WEBSITE_DIR}]"
    echo "Build may have failed - check build output"
    return 1
  fi

  local note_count
  note_count=$(find "${WEBSITE_DIR}/notes" -type f | wc -l)

  # validate note count is greater than 200
  if [[ "${note_count}" -lt 200 ]]; then
    throw "ERROR: Expected at least 200 notes, but found only ${note_count} in [${WEBSITE_DIR}/notes]"
  fi
}

_validate_prerequisites() {
  echo.func "${@}"

  eai2 shell.is_command_defined aws
  eai2 aws.profile.set "${AWS_PROFILE_TO_USE:?}"
  eai2 validate_website_directory_exists
}

# Publishing Functions

publish_to_s3() {
  echo.func "${@}"

  cdi "${WEBSITE_DIR}"

  # Use eai2 for AWS operation
  # --delete: Remove files in S3 that aren't in local build
  # AWS CLI automatically uses ETags to avoid re-uploading unchanged files
  eai2 aws s3 sync . "s3://${S3_BUCKET}" --region "${AWS_REGION}" --delete

  echo "✓ Published to S3. Site URL: ${SITE_URL}"
}



# Main Function

_echo.before(){
    echo "========================================="
    echo "Publishing Dendron Website"
    echo "========================================="
}

_echo.after(){
  echo ""
  echo "========================================="
  echo "Publishing completed successfully!"
  echo "Site URL: ${SITE_URL}"
  echo "========================================="
}



main() {
  echo.func "${@}"
  _echo.before

  eai2 _validate_prerequisites
  eai2 publish_to_s3

  _echo.after
}

# Run main function with all arguments
main "$@"
