#!/usr/bin/env bash
# __enable_bash_strict_mode__

export URL="http://localhost:5173/"
_browser_open(){
  sleep 1
  web "${URL}"
}

_is_browser_running_at_URL(){
  curl --silent --head "${URL}" | head -n 1 | grep "200 OK"
}

_verify_browser_not_running_at_URL() {
  _is_browser_running_at_URL&& {
    ports 5173 | killm

    _is_browser_running_at_URL && throw "Browser is already running at ${URL}. Please close it before starting the development server."
  }
}

main() {
  _verify_browser_not_running_at_URL

  npm install

  _browser_open &
  npm run dev
}

main "${@}"
