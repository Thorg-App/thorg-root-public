aws.profile.set(){
  local profile="${1:?profile}"

  _lines.has_exact_match.or_throw "$(aws.profile.list)" "${profile:?}"

  export AWS_PROFILE="${profile:?}"
  echo.green "Switched to profile: [${profile:?}]" >&2
}
export -f aws.profile.set

aws.profile.list() {
  if [ -f ~/.aws/credentials ]; then
    grep '^\[' ~/.aws/credentials | sed 's/\[//g' | sed 's/\]//g'
  else
    echo "No credentials file found at ~/.aws/credentials"
  fi
}
export -f aws.profile.list