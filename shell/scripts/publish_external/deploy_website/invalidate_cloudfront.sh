#!/usr/bin/env bash

__enable_bash_strict_mode__

export CLOUDFRONT_DISTRIBUTION_ID="EASJ17M1ZP53K"

main() {
    echo.func "${@}"

    echo "Invalidating CloudFront distribution..."
    echo "  Distribution ID: ${CLOUDFRONT_DISTRIBUTION_ID}"
    echo "  Paths: /*"

    # Use eai2 for AWS operation with JSON output
    # Note: CloudFront is a global service, no --region parameter needed
    local invalidation_output
    invalidation_output=$(eai2 aws cloudfront create-invalidation \
      --distribution-id "${CLOUDFRONT_DISTRIBUTION_ID}" \
      --paths "/*" \
      --output json)

    # Extract invalidation ID using jq
    local invalidation_id
    invalidation_id=$(echo "${invalidation_output}" | jq -r '.Invalidation.Id // "unknown"')

    echo "✓ CloudFront invalidation created"
    echo "  Invalidation ID: ${invalidation_id}"
    echo "  Note: Invalidation may take 1-5 minutes to complete"
}

main "${@}"