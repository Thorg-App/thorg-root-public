# Checks if the current git repository is a submodule by verifying
# that .git is a file pointing to the parent repo's modules directory
git.is_submodule(){
  local git_repo_root="$(git.repo_root)"
  local git_path="${git_repo_root}/.git"

  # Submodules have .git as a file (not a directory)
  if [[ -f "${git_path}" ]]; then
    # Verify it points to a modules directory
    #
    # We need this verification as .git will be a file when we are working with
    # [GIT Worktree](http://www.glassthought.com/notes/zl9l5lkzarnmc5zz413295v)
    local git_content="$(cat "${git_path}")"

    if [[ "${git_content}" == gitdir:*/.git/modules/* ]]; then
      return ${TRUE:?}
    fi
  fi

  return ${FALSE:?}
}
export -f git.is_submodule

git.submodule.get_parent_repo_root() {
  local superproject="$(git rev-parse --show-superproject-working-tree 2>/dev/null)"

  if [[ -n "${superproject}" ]]; then
    echo "${superproject}"
    return ${TRUE:?}
  else
    throw "Not in a submodule - cannot get parent repo root. PWD=[${PWD}]"
  fi
}
export -f git.submodule.get_parent_repo_root