# Given file path as
# /usr/local/workplace/thorg-root/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/impl/SomeIntegTest.kt
#
# This will extract class name starting using `com` to push off of.
#
# In this case, it will return
# com.thorg.core.index.impl.SomeIntegTest
kt.get_full_class_name(){
  echo.func "${@}"

  local file_path="${1:?file_path}"

  # if /com/ is not found then throw
  if [[ "${file_path:?}" != *"/com/"* ]]; then
    throw "kt.get_full_class_name: file_path does not contain /com/ in it. file_path=${file_path:?}"
  fi

  local partial_class_name
  # Extract the part after /com/ and replace / with .
  partial_class_name=$(echo "${file_path:?}" | sed -n 's|.*\/com\/\(.*\)\.kt|\1|p' | tr '/' '.')

  local full_class_name="com.${partial_class_name:?}"

  echo "${full_class_name:?}"
}
define_pipe_wrapped_function file_path.kt.get_full_class_name kt.get_full_class_name

# [kt.lint_in_current_lib](thorg://notes/46c2qm6srwgxda9xzev957f)
kt.lint_in_current_lib() {

  # Auto-formats all kotlin files within a src/ or test/ folder of the current library.
  # Excludes build/ folders.

  # using brew since 'dnf' on fedora did not have ktlint
  brew_install_if_missing ktlint

  # The first argument is the custom .editorconfig path (optional)
  editorconfig_path="${THORG_ROOT}/.code_style_config/.editorconfig"

  [[ -f "${editorconfig_path:?}" ]] || throw "File was not found at ${editorconfig_path:?}"

  stdout_file="$(mktemp /tmp/ktlint_stdout.XXXXXX)"
  stderr_file="$(mktemp /tmp/ktlint_stderr.XXXXXX)"

  if ktlint '**/src/**/*.kt' '**/test/**/*.kt' '!**/build' --format --editorconfig="${editorconfig_path:?}" > "${stdout_file:?}" 2> "${stderr_file:?}"; then
    echo.dim "ktlint: found no formatting issues."
  else
    echo.dim.bold "Formatting issues detected by ktlint that can't be auto-corrected. NOT aborting build. Standard output is in='${stdout_file:?}', Error output is in='${stderr_file:?}'."
  fi
}
export -f kt.lint_in_current_lib
