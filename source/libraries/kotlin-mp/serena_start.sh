#!/usr/bin/env bash

main() {
  vintrin_env_required
  
  mcp.serena.start_server_streamable_http
}

main "${@}"
