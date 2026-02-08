npm.install_global_package_if_missing() {
  local package_name="$1"

  if [[ $(npm list -g $package_name | grep empty) ]]; then
    echo "$package_name is not installed. Now installing globally via npm."
    npm install -g $package_name
  else
    echo "$package_name is already installed. Skipping install."
  fi
}

export -f npm.install_global_package_if_missing

npm.install_local_package_if_missing() {
  local package_name="$1"

  if [[ $(npm list $package_name | grep empty) ]]; then
    echo "$package_name is not installed in project. Now installing locally via npm."
    npm install $package_name
  else
    echo "$package_name is already installed. Skipping install."
  fi
}

export -f npm.install_local_package_if_missing