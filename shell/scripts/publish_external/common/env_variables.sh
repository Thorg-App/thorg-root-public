
# Constants
export WORKSPACE_FOR_EXTERNAL_PUBLISH="${THORG_ROOT:?}/dendron_notes_external"
export NEXT_DIR="${WORKSPACE_FOR_EXTERNAL_PUBLISH:?}/.next"
export VAULT_FOR_EXTERNAL_PUBLISH="${WORKSPACE_FOR_EXTERNAL_PUBLISH:?}/thorg-vault-external"
export OUT_DIR="${NEXT_DIR:?}/out"
export WEBSITE_DIR="${OUT_DIR:?}"
export OUT_INDEX_FILE="${OUT_DIR:?}/index.html"

# [AWS-account](thorg://notes/o486c3rddgguobfzti6siav) Configuration
export AWS_PROFILE_TO_USE="thorg.s3-cloudfront-deployer"
# This profile is expected to be setup locally on the machine
# that is doing the publish.
export AWS_PROFILE_TO_USE_TO_PUBLISH_DOC_WEBSITE="thorg.s3-cloudfront-deployer"
export S3_BUCKET="website-content-notes-thorg-app"
export AWS_REGION="us-west-1"
export SITE_URL="https://notes.thorg.app"

# Constants
export NODE_VERSION="18"
export DENDRON_CLI_VERSION="0.119.0"

export PUBLISH_EXTERNAL_SCRIPT_DIR="${THORG_ROOT:?}/shell/scripts/publish_external"

export MIN_EXPECTED_MD_FILES_IN_EXTERNAL_VAULT=200
