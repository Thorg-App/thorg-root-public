# Note this will be used by init.sh to initialize repo. Hence, we should
# not depend on custom functions or variables from init.sh.
_configure_ktlint_plugin_for_intellij(){
  local dest_file="${1:?dest_file}"

  local src_file="${THORG_ROOT:?}/.code_style_config/.editorconfig"

  if [[ -f "${dest_file}" ]]; then
  	rm "${dest_file:?}" || {
  	  echo "Error: Failed to remove existing file ${dest_file:?}"
      return 1
  	}
  fi

  # Adding symlink creating to root editorconfig file from kotlin-mp. This is done
  # for Ktlint plugin to be work in Intellij as it looks for .editorconfig file in
  # the root of the project.
  ln -s "${src_file:?}" "${dest_file:?}" || {
    echo "Error: Failed to create symlink for ${dest_file:?}"
    return 1
  }
}

# [Ktlint Plugin for JetBrains IDEs | JetBrains Marketplace](https://plugins.jetbrains.com/plugin/15057-ktlint)
#
# Related note: [Plugin Ktlint](thorg://notes/7sskjnup3he2m3lbgakr2ea)
main() {
  _configure_ktlint_plugin_for_intellij "${THORG_ROOT:?}/source/libraries/kotlin-mp/.editorconfig" || return 1

  # This .editorconfig is not there anymore.
  #
  # _configure_ktlint_plugin_for_intellij "${THORG_ROOT:?}/source/libraries/kotlin-mp/kotlin-jvm/.editorconfig" || return 1
}

main "${@}" || exit 1
