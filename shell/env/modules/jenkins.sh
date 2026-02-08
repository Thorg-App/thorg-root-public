# shellcheck disable=SC2120

# Default jenkins directory is ~/.jenkins
export JENKINS_HOME="${HOME:?}/.jenkins"
export _THORG_JENKINS__JOB_NAME="thorg-ci"

# Add the following to your .bashrc to open Jenkins in
# Blue Ocean by default, when 'jenkins.open_in_web_browser' is used:
# ```
# export _THORG_JENKINS__OPEN_IN_BLUE_OCEAN=true
# ```
env.set_env_var_if_empty _THORG_JENKINS__OPEN_IN_BLUE_OCEAN "${FALSE_STR:?}"

# Jenkins access repository management
# shellcheck disable=SC2120
_jenkins.ensure_repo_exists() {
  echo.func "${@}"

  local repo_dir="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access"
  local repo_url="git@gitlab.com:thorg/jenkins-access.git"

  {
      if [[ ! -d "$repo_dir" ]]; then
        echo.log "Jenkins access repository does not exist. Cloning from $repo_url"
        mkdir -p "$(dirname "$repo_dir")" || throw "Failed to create directory for Jenkins access repository"
        git clone "$repo_url" "$repo_dir" || throw "Failed to clone Jenkins access repository"
      else
        echo.log "Jenkins access repository exists. Pulling latest changes"
        (cd "$repo_dir" && git pull origin main) || throw "Failed to pull latest changes from Jenkins access repository"
      fi
  } >&2

  echo.log "Jenkins access repository is ready at $repo_dir"
}
export -f _jenkins.ensure_repo_exists

_jenkins.update_file() {
  echo.func "${@}"

  local file_path="${1:?file path is required}"
  local content="${2:?content is required}"

  # Ensure parent directory exists
  mkdir -p "$(dirname "$file_path")" || throw "Failed to create directory for $file_path"

  # Write content to file
  echo "$content" > "$file_path" || throw "Failed to write content to $file_path"

  echo.log "Successfully updated $file_path"
}
export -f _jenkins.update_file

jenkins.update_password() {
  echo.func "${@}"

  local password="${1:?Jenkins password is required}"

  # Ensure repository exists and is up to date
  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  # Update password file
  local password_file="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/jenkins-password.txt"
  _jenkins.update_file "$password_file" "$password"

  # Push changes
  _jenkins.push_changes "Update Jenkins password"

  echo.green "Jenkins password has been updated and pushed successfully" >&2
}
export -f jenkins.update_password

jenkins.update_endpoint() {
  echo.func "${@}"

  local endpoint="${1:?Jenkins endpoint is required}"

  # Ensure repository exists and is up to date
  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  # Update endpoint file
  local endpoint_file="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/jenkins-public-endpoint.txt"
  _jenkins.update_file "$endpoint_file" "$endpoint"

  # Push changes
  _jenkins.push_changes "Update Jenkins endpoint"

  echo.green "Jenkins endpoint has been updated and pushed successfully" >&2
}
export -f jenkins.update_endpoint

# Function to push changes to the repository
_jenkins.push_changes() {
  echo.func "${@}"

  local commit_message="${1:?commit message is required}"
  local repo_dir="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access"

  # Check if repository exists
  [[ ! -d "$repo_dir" ]] && throw "Jenkins access repository does not exist: $repo_dir"

  # Push changes
  (
    cd "$repo_dir" || throw "Failed to change directory to $repo_dir"

    # Check if there are changes to commit
    if git status --porcelain | grep -q .; then
      git add . || throw "Failed to stage changes in Jenkins access repository"
      git commit -m "$commit_message" || throw "Failed to commit changes in Jenkins access repository"
      git push origin main || throw "Failed to push changes to Jenkins access repository"
      echo.log "Successfully pushed changes to Jenkins access repository"
    else
      echo.log "No changes to commit in Jenkins access repository"
    fi
  ) || throw "Failed to push changes to Jenkins access repository"
}
export -f _jenkins.push_changes

# Function to update both password and endpoint in one operation
jenkins.update_credentials() {
  echo.func "${@}"

  local password="${1:?Jenkins password is required}"
  local endpoint="${2:?Jenkins endpoint is required}"

  # Ensure repository exists and is up to date
  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  # Update password file
  local password_file="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/jenkins-password.txt"
  _jenkins.update_file "$password_file" "$password"

  # Update endpoint file
  local endpoint_file="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/jenkins-public-endpoint.txt"
  _jenkins.update_file "$endpoint_file" "$endpoint"

  # Push changes
  _jenkins.push_changes "Update Jenkins credentials"

  echo.green "Jenkins credentials have been updated and pushed successfully" >&2
}
export -f jenkins.update_credentials

# Private function to get file content
_jenkins.get_file_content() {
  echo.func "${@}"

  local file_path="${1:?file path is required}"
  local file_description="${2:?file description is required}"

  # Ensure repository exists and is up to date
  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  # Check if file exists
  [[ ! -f "$file_path" ]] && throw "Jenkins $file_description file does not exist: $file_path"

  # Read file content
  local content
  content=$(cat "$file_path") || throw "Failed to read Jenkins $file_description file"

  echo "$content"
}
export -f _jenkins.get_file_content

# Function to get Jenkins password
jenkins.mac.get_password() {
  echo.func "${@}"

  local password_file="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/jenkins-password.txt"
  local password

  password=$(_jenkins.get_file_content "$password_file" "password") || throw "Failed to get Jenkins password"

  # Output the actual password to stdout for piping
  echo "$password"
  # Send status message to stderr
  echo.green "Jenkins password retrieved successfully" >&2
}
export -f jenkins.mac.get_password

# Function to get Jenkins endpoint
jenkins.mac.get_endpoint() {
  echo.func "${@}"

  # Our endpoint is now stable.
  #
  # [Cloudflared Setup for Jenkins stable endpoint](thorg://notes/x2gbqphvkus6s0hevi8qsx1)
  local endpoint="https://jenkins.thorg.app/"

  echo.log "endpoint: ${endpoint:?}"

  # Output the actual endpoint to stdout for piping
  echo "${endpoint:?}"

  # Send status message to stderr
  echo.green "Jenkins endpoint retrieved successfully" >&2
}
export -f jenkins.mac.get_endpoint



# shellcheck disable=SC2155
jenkins.open_in_web_browser(){
  echo.func "${@}"

  local endpoint="$(jenkins.mac.get_endpoint)"
  local password="$(jenkins.mac.get_password)"

  if [[ "${_THORG_JENKINS__OPEN_IN_BLUE_OCEAN}" == "${TRUE_STR:?}" ]]; then
    endpoint="${endpoint:?}/blue/organizations/jenkins/${_THORG_JENKINS__JOB_NAME:?}/activity"
  else
    # https://jenkins.thorg.app/job/thorg-ci/
    endpoint="${endpoint:?}/job/${_THORG_JENKINS__JOB_NAME:?}/"
  fi

  # If the user has their own _web_browser function defined let's use that,
  # otherwise we can fall onto our defined function for opening in chrome.
  if shell.is_command_defined _web_browser; then
    echo.log "Found user defined [_web_browser] function using it to open jenkins endpoint..."
    _web_browser "${endpoint:?}"
  else
    echo.log "No user defined [_web_browser] function found, using default chrome function to open jenkins endpoint..."

    thorg.tools.chrome "${endpoint:?}"
  fi

  echo "--------------------------------------------------------------------------------"
  echo "Opening Jenkins in Chrome..."
  echo.green "username: admin"
  echo.green "password: ${password:?}"
}

_jenkins.password_on_this_build_machine(){
  cat "${JENKINS_HOME:?}/secrets/initialAdminPassword"
}
export -f _jenkins.password_on_this_build_machine

# Windows Jenkins password file path
_JENKINS_WINDOWS_PASSWORD_FILE="${THORG_ROOT:?}/source/tools/jenkins/untracked/jenkins-access/windows/jenkins-windows-password.txt"

# Function to get Windows Jenkins password
jenkins.windows.get_password() {
  echo.func "${@}"

  local password_file="${_JENKINS_WINDOWS_PASSWORD_FILE:?}"
  local password

  password=$(_jenkins.get_file_content "$password_file" "Windows password") || {
    echo.error "Failed to get Windows Jenkins password from [${password_file}]"
    echo.error "The password file does not exist or cannot be read."
    echo.error ""
    echo.error "To fix this, retrieve the password from Windows Jenkins and run:"
    echo.error "  jenkins.windows.update_password '<password>'"
    echo.error ""
    echo.error "The password can be found in the output of 2-Start-Jenkins.ps1"
    echo.error "or in C:\\Jenkins\\secrets\\initialAdminPassword on the Windows machine."
    throw "Windows Jenkins password not available"
  }

  echo "$password"
  echo.green "Windows Jenkins password retrieved successfully" >&2
}
export -f jenkins.windows.get_password

# Function to get Windows Jenkins endpoint
jenkins.windows.get_endpoint() {
  echo.func "${@}"

  local endpoint="https://jenkins-windows.thorg.app/"
  echo.log "endpoint: ${endpoint:?}"
  echo "${endpoint:?}"
  echo.green "Windows Jenkins endpoint retrieved successfully" >&2
}
export -f jenkins.windows.get_endpoint

# Function to update Windows Jenkins password in git repo
jenkins.windows.update_password() {
  echo.func "${@}"

  local password="${1:?Windows Jenkins password is required}"

  _jenkins.ensure_repo_exists || throw "Failed to ensure Jenkins access repository exists"

  local password_file="${_JENKINS_WINDOWS_PASSWORD_FILE:?}"
  _jenkins.update_file "$password_file" "$password"
  _jenkins.push_changes "Update Windows Jenkins password"

  echo.green "Windows Jenkins password has been updated and pushed successfully" >&2
}
export -f jenkins.windows.update_password

# Function to open Windows Jenkins in web browser
jenkins.windows.open_in_web_browser() {
  echo.func "${@}"

  local endpoint
  local password
  endpoint=$(jenkins.windows.get_endpoint)
  password=$(jenkins.windows.get_password)

  if shell.is_command_defined _web_browser; then
    _web_browser "${endpoint:?}"
  else
    thorg.tools.chrome "${endpoint:?}"
  fi

  echo "--------------------------------------------------------------------------------"
  echo "Opening Windows Jenkins in browser..."
  echo.green "username: admin"
  echo.green "password: ${password:?}"
}
export -f jenkins.windows.open_in_web_browser



