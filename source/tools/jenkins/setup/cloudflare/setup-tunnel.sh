#!/usr/bin/env bash
# [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
# @AnchorPoint("anchor_point.cloudflared_setup_tunnel_script")

set -euo pipefail

readonly TUNNEL_NAME="jenkins-tunnel"
readonly JENKINS_HOSTNAME="jenkins.thorg.app"
readonly JENKINS_PORT="8080"
readonly CLOUDFLARED_DIR="${HOME}/.cloudflared"
readonly CONFIG_FILE="${CLOUDFLARED_DIR}/config.yml"

ensure_tmux() {
  if [[ -z "${TMUX:-}" ]]; then
    throw "Not inside tmux, run this in tmux session."
  fi
}

ensure_cloudflared_installed() {
  if type cloudflared &> /dev/null; then
    echo "✓ cloudflared is installed"
    return 0
  fi

  echo "--------------------------------------------------------------------------------"
  echo.yellow "Cloudflared is missing - installing..."
  echo "More info in [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)"

  eai2 brew install cloudflared
}

ensure_cloudflared_authenticated() {
  if [[ -f "${CLOUDFLARED_DIR}/cert.pem" ]]; then
    echo "✓ cloudflared is authenticated"
    return 0
  fi

  echo "--------------------------------------------------------------------------------"
  echo.yellow "cloudflared not authenticated - logging in..."
  eai2 cloudflared tunnel login

  echo.yellow "You will need to setup DNS like [DNS-record-setup](thorg://notes/gfdc1eh0tnikps9t19calv9)"
}

get_tunnel_uuid() {
  cloudflared tunnel list --output json 2>/dev/null \
    | jq -r --arg name "${TUNNEL_NAME}" '.[] | select(.name == $name) | .id' \
    | head -1
}

ensure_tunnel_exists() {
  local tunnel_uuid
  tunnel_uuid=$(get_tunnel_uuid)

  if [[ -n "${tunnel_uuid}" ]]; then
    echo "✓ Tunnel [${TUNNEL_NAME}] exists with UUID=[${tunnel_uuid}]"
    return 0
  fi

  echo "--------------------------------------------------------------------------------"
  echo.yellow "Tunnel [${TUNNEL_NAME}] does not exist - creating..."
  eai2 cloudflared tunnel create "${TUNNEL_NAME}"
}

get_credentials_file() {
  local tunnel_uuid
  tunnel_uuid=$(get_tunnel_uuid)

  if [[ -z "${tunnel_uuid}" ]]; then
    throw "Cannot find tunnel UUID for [${TUNNEL_NAME}]"
  fi

  local creds_file="${CLOUDFLARED_DIR}/${tunnel_uuid}.json"
  if [[ ! -f "${creds_file}" ]]; then
    throw "Credentials file not found at [${creds_file}]"
  fi

  echo "${creds_file}"
}

ensure_config_file() {
  local credentials_file
  credentials_file=$(get_credentials_file)

  if [[ -f "${CONFIG_FILE}" ]]; then
    # Verify config has ingress rules
    if grep -q "^ingress:" "${CONFIG_FILE}"; then
      echo "✓ Config file exists with ingress rules at [${CONFIG_FILE}]"
      return 0
    fi
    echo.yellow "Config file exists but missing ingress rules - recreating..."
  fi

  echo "--------------------------------------------------------------------------------"
  echo.yellow "Creating config file at [${CONFIG_FILE}]..."

  cat > "${CONFIG_FILE}" <<EOF
tunnel: ${TUNNEL_NAME}
credentials-file: ${credentials_file}
protocol: http2

ingress:
  - hostname: ${JENKINS_HOSTNAME}
    service: http://localhost:${JENKINS_PORT}
  - service: http_status:404
EOF

  echo "✓ Config file created"
  cat "${CONFIG_FILE}"
}


run_tunnel() {
  echo "--------------------------------------------------------------------------------"
  echo "Starting tunnel [${TUNNEL_NAME}]..."
  echo "Jenkins will be accessible at: https://${JENKINS_HOSTNAME}"
  echo "Using caffeinate to prevent macOS Maintenance Sleep..."
  echo "--------------------------------------------------------------------------------"

  # caffeinate -s: Prevent system sleep while cloudflared is running.
  # WHY: macOS enters "Maintenance Sleep" even with sleep=0 in pmset,
  # which disrupts network connections and kills the tunnel.
  caffeinate -s cloudflared tunnel run "${TUNNEL_NAME}"
}

main() {
  ensure_tmux
  ensure_cloudflared_installed
  ensure_cloudflared_authenticated
  ensure_tunnel_exists
  ensure_config_file
  # DNS is done manually see [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
  run_tunnel
}

main "${@}" || exit 1
