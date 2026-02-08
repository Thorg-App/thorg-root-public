#!/usr/bin/env bash

# thorg_cli.ping.sh
# Usage: ./thorg_cli.ping.sh
# Checks if the Thorg server is running and responsive

main() {
  local response=$(curl --request GET \
      http://localhost:${THORG_SERVER_PORT:?}/ping \
      --header "Content-Type: application/json" \
      --silent \
      --write-out "\n%{http_code}" \
      --max-time 2)

  local http_code=$(echo "$response" | tail -n1)
  local body=$(echo "$response" | sed '$d')

  if [ "$http_code" = "200" ]; then
      echo.log "✅ Thorg server is responding as expected. HTTP Status Code: $http_code"
      if [ -n "$body" ]; then
          echo "$body"
      fi
      exit 0
  else
      echo.log "🚫 Thorg server is NOT responding as expected. HTTP Status Code: $http_code"
      if [ -n "$body" ]; then
          echo "$body"
      fi
      exit 1
  fi
}

main "${@}"