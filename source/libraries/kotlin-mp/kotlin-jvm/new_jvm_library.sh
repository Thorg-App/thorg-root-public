_commit_all_jvm() {
  eai2 cd "${THORG_KOTLIN_JVM_ROOT:?}"
  git add .
  git commit -m "${1:?message for commit}"
}

main() {
  local pkg_name
  pkg_name="${1:?package_name}"

  local package_path
  package_path="${THORG_KOTLIN_JVM_ROOT:?}/${pkg_name:?}"

  # Verify that the package does not already exist in settings.gradle.kts
  if grep --quiet --ignore-case "${pkg_name}" "./settings.gradle.kts"; then
    throw "Package ${pkg_name} already exists in settings.gradle.kts"
  fi

  # Verify that the package does not already exist in the file system.
  [[ -d "${package_path}" ]] && throw "Package already exists: ${package_path:?}"

  # Gradle appears to need package dir to exist before it can init a package.
  mkdir "${package_path:?}"

  eai2 cp -r "${THORG_KOTLIN_JVM_ROOT:?}/.template/template-for-jvm-lib/"* "${package_path:?}"

  if ! echo "include(\"${pkg_name:?}\")" >> "${THORG_KOTLIN_JVM_ROOT:?}/settings.gradle.kts"; then
    throw "Failed to add package to settings.gradle.kts"
  fi

  # Commit the initial package so that we have a record of commit from gradle.
  _commit_all_jvm "Add package: ${pkg_name:?} using .template/template-for-jvm-lib (./new_jvm_library.sh)"
}

main "${@}" || exit 1
