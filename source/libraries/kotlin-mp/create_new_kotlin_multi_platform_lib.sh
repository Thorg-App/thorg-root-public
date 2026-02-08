KOTLIN_TEMPLATE_DIR="${THORG_KOTLIN_MP_ROOT:?}/_templates/kotlinMPLibraryTemplate"

# Validates that library name matches the naming convention for the selected Gradle plugin.
#
# Args:
#   $1 - library name
#   $2 - build logic plugin name
#
# Returns:
#   0 if valid, 1 if invalid (with error messages)
validate_library_name_matches_plugin() {
  local lib_name="${1:?library name}"
  local plugin_name="${2:?plugin name}"

  if [[ "${plugin_name}" == "buildlogic.kotlin-multiplatform-with-node-js" ]]; then
    if [[ ! "${lib_name}" =~ NodeJS$ ]]; then
      echo.yellow "ERROR: Library name must end with 'NodeJS' when using buildlogic.kotlin-multiplatform-with-node-js plugin."
      echo.yellow "Current library name: ${lib_name}"
      echo.yellow "Example valid name: ${lib_name}NodeJS"
      return 1
    fi
  elif [[ "${plugin_name}" == "buildlogic.kotlin-multiplatform-with-shared-js" ]]; then
    if [[ ! "${lib_name}" =~ Shared$ ]]; then
      echo.yellow "ERROR: Library name must end with 'Shared' when using buildlogic.kotlin-multiplatform-with-shared-js plugin."
      echo.yellow "Current library name: ${lib_name}"
      echo.yellow "Example valid name: ${lib_name}Shared"
      return 1
    fi
  elif [[ "${plugin_name}" == "buildlogic.kotlin-multiplatform" ]]; then
    # Regular multiplatform plugin - no special naming requirement, but should not end with NodeJS or Shared
    if [[ "${lib_name}" =~ (NodeJS|Shared)$ ]]; then
      echo.yellow "ERROR: Library name should not end with 'NodeJS' or 'Shared' when using buildlogic.kotlin-multiplatform plugin."
      echo.yellow "Current library name: ${lib_name}"
      echo.yellow "Those suffixes are reserved for JavaScript-enabled libraries."
      return 1
    fi
  else
    echo.yellow "ERROR: Unknown plugin: ${plugin_name}"
    return 1
  fi

  return 0
}

# [create_new_kotlin_library](thorg://notes/z0ffyhcv5t308d1xdrk1fis)
#
# Description: Creates a kotlin multiplatform library, using template.
# Usage: create_new_kotlin_multi_platform_lib.sh nameOfLib
#
# @AnchorPoint("anchor_point.SeeerEEuYvVzDMBGFl3tCrq6")
main(){
  # Make sure THORG_ROOT env variable is set.
  if [[ -z "${THORG_ROOT}" ]]; then
    echo "THORG_ROOT env variable is not set."
    return 1
  fi
  
  eai2 git.is_clean

  # Make sure we were given a name of the library to create.
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Given library name. Creates a kotlin multiplatform library, using template."
    echo "  Additional info for this script to be found at [create_new_kotlin_library](thorg://notes/z0ffyhcv5t308d1xdrk1fis) "
    echo "NO-OP: Missing library name (expected as first argument)."
    echo.green "${FUNCNAME[0]} name_of_lib"
    return 1
  fi

  cli.ask_yes_no "Have you looked at [create_new_kotlin_library](thorg://notes/z0ffyhcv5t308d1xdrk1fis)?" || {
    echo.yellow "NO-OP: You really should go look at documentation when prompted from scripts..."
    exit 1
  }

  # Set variables
  local lib_name="${1:?library name}"
  local lib_dest_dir="${THORG_ROOT}/source/libraries/kotlin-mp/${lib_name}"
  local template_dir="${KOTLIN_TEMPLATE_DIR}"
  dir.verify_exists "${template_dir:?}"

  # Make sure directory for library that we are attempting to create
  # doesnt already exist.
  if [[ -d "${lib_dest_dir}" ]]
  then
  	echo.yellow "NO-OP: Directory ${lib_dest_dir} already does exists."
  	return 1
  fi

  export BUILD_LOGIC_PLUGIN_NAME
  BUILD_LOGIC_PLUGIN_NAME="$({
    # [Gradle Plugin](thorg://notes/k5o3z10393y5edq4sppji0k)
    #
    # buildlogic.kotlin-multiplatform - Regular JVM/iOS (no JS)
    # buildlogic.kotlin-multiplatform-with-shared-js - JVM/iOS + JS (Browser + Node.js, for UI libraries)
    # buildlogic.kotlin-multiplatform-with-node-js - JVM/iOS + JS (Node.js only, for backend/CLI libraries)
    echo "buildlogic.kotlin-multiplatform"
    echo "buildlogic.kotlin-multiplatform-with-shared-js"
    echo "buildlogic.kotlin-multiplatform-with-node-js"
  } | fzf --prompt="Enter build logic plugin to use for this library:")"
  [[ -n "${BUILD_LOGIC_PLUGIN_NAME}" ]] || throw "You didn't choose build logic plugin name. See more at [Gradle Plugin](thorg://notes/k5o3z10393y5edq4sppji0k)"

  # Validate library name matches the plugin naming convention
  validate_library_name_matches_plugin "${lib_name}" "${BUILD_LOGIC_PLUGIN_NAME}" || return 1


  # Copy the actual template
  eai2 cp -r "${template_dir}" "${lib_dest_dir}"
  local build_gradle_source="${lib_dest_dir:?}/ReplaceMe.build.gradle.kts"
  local build_gradle_dest="${lib_dest_dir:?}/${lib_name:?}.build.gradle.kts"
  [[ -f "${build_gradle_source:?}" ]] || throw "File was not found at [${build_gradle_source:?}]. The script wanted to move this file to its destination that aligns with lib but failed to do so."
  eai2 _templatize_relaxed_shell_syntax "${build_gradle_source:?}" > "${build_gradle_dest:?}"
  eai2 rm "${build_gradle_source:?}"
  # We arent updating settings as the file should get included by the following script:
  # [script includeSubprojects](thorg://notes/4jm0j2pbd6mitijw84d8lci)
  #
  # local kotlin_mp_settings_gradle_kts="${THORG_ROOT:?}/source/libraries/kotlin-mp/settings.gradle.kts"
    # Include the library in the root project.
    #  echo "" >> "${kotlin_mp_settings_gradle_kts:?}"
    #  echo "include(\"${lib_name}\")" >> "${kotlin_mp_settings_gradle_kts:?}"

  # Do default git reset, so that anything in staging is moved out of staging,
  # so that we only commit the created library.
  eai2 cd ${THORG_ROOT}
  eai2 git reset .

  # Commit the changes.
  eai2 git add "${lib_dest_dir}"
  # git add "${kotlin_mp_settings_gradle_kts:?}"
  eai2 git commit -m "Created kotlin library_name=${lib_name}, using [create_new_kotlin_multi_platform_lib.sh] ('ReplaceMe' instances need to be replaced)."

  echo.green "Created and committed kotlin multiplatform library at: ${lib_dest_dir}."
  echo ""
  echo "Refer to README.md for further instructions:"
  cat "${lib_dest_dir}/README.md"

  # Gradle appears to not build the new add library properly immediately after adding as a subproject.
  # Cleaning the project ensures that the new library is included in the next kotlin-mp project build.
  echo.green "Cleaning kotlin-mp gradle project"
  cd "${THORG_ROOT}/source/libraries/kotlin-mp" || return 1
  ./gradlew clean
}

main "$@"
