

git.no_untracked_files() {
  # Check if there are no untracked files
  # 'git ls-files --others --exclude-standard' lists untracked files that are not ignored
  # Returns 0 (true) if no untracked files, 1 if some exist, 2 on error
  local files
  files="$(git ls-files --others --exclude-standard)" || return 2
  [ -z "$files" ]
}
export -f git.no_untracked_files

git.is_clean() {
  git update-index -q --refresh
  git diff-index --quiet HEAD -- && git.no_untracked_files
}
export -f git.is_clean

git.is_clean.ignore_submodules() {
  git update-index -q --refresh
  git diff-index --quiet --ignore-submodules=all HEAD -- && git.no_untracked_files
}
export -f git.is_clean.ignore_submodules

git.is_clean.announce() {
  if git.is_clean; then
    echo "$PWD is Clean."
    return 0
  else
    echo "$PWD is NOT clean. (commit your changes)"
    return 1
  fi
}
export -f git.is_clean.announce

git.clean_removeUntrackedFiles() {
  git clean -fd -x
}
export -f git.clean_removeUntrackedFiles

git.submodule.init_and_update_recursive() {
  git submodule update --init --recursive || return 1
}
export -f git.submodule.init_and_update_recursive

git.log_noColor() {
  git log --graph --abbrev-commit --decorate --date=relative --format=format:'%h - (%ar) %s - %an %d' --all
}
export -f git.log_noColor

git.log_pretty() {
  git log --graph --abbrev-commit --decorate --date=relative --format=format:'%C(bold blue)%h%C(reset) - %C(bold green)(%ar)%C(reset) %C(white)%s%C(reset) %C(dim white)- %an%C(reset)%C(bold yellow)%d%C(reset)' --all --color
}
export -f git.log_pretty

# Gets the commit hash for the commit where the current branch
# branched off of the given branch.
git.get.branching_off_commit.of_current_HEAD_from_branch.throws() {
    echo.func "${@}"

    local branch_name="$1"

    if [ -z "$branch_name" ]; then
        interrupt "Error: Please provide a branch name."
    fi

    # shellcheck disable=SC2155
    local branch_off_commit=$(git merge-base HEAD "$branch_name")

    if [ -z "$branch_off_commit" ]; then
        interrupt "Error: Could not find the branching commit."
    fi

    echo "$branch_off_commit"
}
export -f git.get.branching_off_commit.of_current_HEAD_from_branch.throws

# Soft resets the current branch to the commit where it branched off of the
# specified branch. Useful for code reviews.
git.reset.soft.to_branching_off_of_commit() {
    local branch_name=$1

    # shellcheck disable=SC2155
    # we are using function that interrupts, so we can to disable this warning.
    local branch_off_commit=$(git.get.branching_off_commit.of_current_HEAD_from_branch.throws "$branch_name")

    echo "Soft resetting to commit: $branch_off_commit"

    git reset --soft "${branch_off_commit:?}"
}
export -f git.reset.soft.to_branching_off_of_commit

alias git.reset.soft.to_branching_off_of_commit.master='git.reset.soft.to_branching_off_of_commit master'

git.branch.delete-all-merged() {
  _git.branch.delete_all_local_with_no_remote
}
export -f git.branch.delete-all-merged

_git.branch.delete_all_local_with_no_remote() {
  echo.green "Deleting all local branches that have deleted in remote."
  git fetch --prune && git branch -vv | grep 'origin/.*: gone]' | awk '{print $1}' | xargs git branch -d
}

git.seconds_since_epoch_for_commit(){
   "${1:?commit}"
}
export -f git.seconds_since_epoch_for_commit

_git.verify_pwd_at_repo_dir(){
  if [[ ! -d ".git" ]]; then
    # git bisect requires to run from the root of the git repo.
  	throw "Directory .git does NOT exists. Please run this from the root of the git repo. Current PWD=$PWD"
  fi
}

git.current_branch.or_HEAD(){
  git rev-parse --abbrev-ref HEAD
}

git.current_branch(){
  local branch=$(git rev-parse --abbrev-ref HEAD)

  if [[ "${branch}" == "HEAD" ]]; then
      throw "Appears we aren't on a branch right now."
  fi

  echo "${branch}"
}
export -f git.current_branch

# Returns the commit hash for the given revision name (like branch name or HEAD) or commit hash.
git.commit_hash() {
  git rev-parse "${1:?revision name or commit hash is required}"
}
export -f git.commit_hash


git.are.same_commit() {
  local pointer1="${1:?First git pointer required}"
  local pointer2="${2:?Second git pointer required}"

  local hash1
  local hash2

  hash1=$(git rev-parse "$pointer1") || throw "Failed to resolve $pointer1"
  hash2=$(git rev-parse "$pointer2") || throw "Failed to resolve $pointer2"

  if [[ "$hash1" == "$hash2" ]]; then
    echo.log "Pointers point to the same commit: $hash1"
    return 0
  else
    echo.log "Pointers differ: $pointer1 -> $hash1, $pointer2 -> $hash2"
    return 1
  fi
}
export -f git.are.same_commit

git.default_branch(){
  git symbolic-ref refs/remotes/origin/HEAD | sed 's@^refs/remotes/origin/@@'
  verify_pipe_status

  # How to setup default remote:
  # git symbolic-ref refs/remotes/origin/HEAD refs/remotes/origin/main
}
export -f git.default_branch

# Validates that we are
# - on default branch
# - in a clean repo
# - default is on the same commit as origin/default
git.verify.clean_on_default_and_synced_with_origin(){
  local dir="${1:?dir}"

  cdi "${dir:?}"
  ei2 git.is_clean
  ei2 git fetch origin

  local default_branch="$(ei2 git.default_branch)"
  local current_branch="$(ei2 git.current_branch)"
  ei2 are_equal "${current_branch:?}" "${default_branch:?}"

  eai2 git.are.same_commit "${default_branch:?}" "origin/${default_branch:?}"
}
export -f git.verify.clean_on_default_and_synced_with_origin