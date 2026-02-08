# Installs thorg-router.scpt as mac Application.
main() {
  # Define variables
  script_file="${THORG_ROOT:?}/source/poc/thorg_url/impl/core/thorg-router.scpt"   # Your AppleScript file
  app_name="ThorgURLHandler"           # Name of the app to be created
  app_path="/Applications/$app_name.app"
  app_plist_path="${app_path:?}/Contents/Info.plist"

  # Check if AppleScript file exists
  if [[ ! -f "$script_file" ]]; then
    echo "AppleScript file not found: $script_file"
    exit 1
  fi

  if [[ -d "$app_path" ]]; then
    echo "Application ${app_name:?} already exists, Removing existing application at: $app_path"
    eai2 rm -rf "${app_path:?}"
  fi

  # Compile the AppleScript into an application
  eai2 osacompile -o "$app_path" "$script_file"

  # Check if the application was created successfully
  if [[ -d "$app_path" ]]; then
    echo "Application successfully created at: $app_path"
  else
    echo "Failed to create application."
    exit 1
  fi

  # Set permissions to ensure the app is executable
  eai2 chmod +x "$app_path/Contents/MacOS/applet"

  # Modify the Info.plist to to allow OS to know that this application
  # handles thorg:// urls.
  #
  # Note we are overriding the entire Info.plist file so as MAC versions upgrade
  # such approach would like be an issue. However, for POC seen as ok.
  ei2 cp "${THORG_ROOT:?}"/source/poc/thorg_url/impl/core/Info.plist "${app_plist_path:?}"

  # Open the application.
  # (I think this might be needed to register the URL scheme handler but should not hurt)
  open /Applications/ThorgURLHandler.app
}

main "${@}" || exit 1
