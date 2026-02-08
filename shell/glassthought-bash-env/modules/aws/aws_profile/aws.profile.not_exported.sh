aws.profile.setup_new(){
  aws configure --profile "${1:?profile}"
}


# Show current active profile
aws.profile.current() {
  if [ -n "$AWS_PROFILE" ]; then
    echo "$AWS_PROFILE"
  else
    echo "default"
  fi
}

aws.profile.switch() {
  aws.profile.list | fzf | cwrite

  if cread_has_data; then
    local profile
    profile="$(cread)"

    aws.profile.set "${profile:?}"
  else
    echo.yellow "No profile selected."
    echo "Current profile remains: [$(aws.profile.current)]"
  fi
}

