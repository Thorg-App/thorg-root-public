#!/usr/bin/env bash
# Snapshots the current HEAD to the public source-available repository.
#
# Uses `git archive` with export-ignore (.gitattributes) to strip submodules
# and private references, then commits the snapshot to the public repo.
#
# Usage: ./snapshot_source_to_public.sh <version-tag>
#   e.g.: ./snapshot_source_to_public.sh v1.2.0
#
# @AnchorPoint("anchor_point.snapshot_source_to_public.E")
set -euo pipefail

PUBLIC_REPO_URL="git@github.com:Thorg-App/thorg-root-public.git"
# Under $HOME (not $THORG_ROOT/.tmp/) to avoid polluting IDE search indexes and
# grep results with a second copy of the entire source tree.
PUBLIC_REPO_DIR="${HOME}/thorg-public-repo-clone"

_get_version(){
  cat "$THORG_VSCODE_ROOT"/package.json | jq .version -r
  verify_pipe_status
}

push_to_public() {
  local version="$1"
  cd "${PUBLIC_REPO_DIR}"
  echo "Pushing snapshot [${version}] to public repository..."
  git push origin main
  git push origin "${version}"
}

main() {
  local version="$(ei2 _get_version)"

  verify_preconditions

  ensure_public_repo_cloned
  prepare_public_repo
  extract_archive_into_public_repo
  commit_and_tag "${version}"

  push_to_public "${version}"
  echo ""
  echo "Snapshot [${version}] pushed to public repository."
}

verify_preconditions() {
  local branch
  branch="$(git rev-parse --abbrev-ref HEAD)"
  if [[ "${branch}" != "master" && "${branch}" != release_* ]]; then
    echo "ERROR: Must be on 'master' or a 'release_*' branch. Current branch: [${branch}]" >&2
    exit 1
  fi

  if ! git diff --quiet || ! git diff --cached --quiet; then
    echo "ERROR: Working tree is not clean. Commit or stash changes first." >&2
    exit 1
  fi
}

ensure_public_repo_cloned() {
  if [[ -d "${PUBLIC_REPO_DIR}/.git" ]]; then
    echo "Public repo already cloned at [${PUBLIC_REPO_DIR}]."
    return
  fi

  echo "Cloning public repo to [${PUBLIC_REPO_DIR}]..."
  mkdir -p "$(dirname "${PUBLIC_REPO_DIR}")"
  git clone "${PUBLIC_REPO_URL}" "${PUBLIC_REPO_DIR}"
}

prepare_public_repo() {
  echo "Preparing public repo..."
  cd "${PUBLIC_REPO_DIR}"

  # Ensure we're on main (GitHub default)
  git checkout main 2>/dev/null || git checkout -b main

  # Remove all tracked files (git add -A later will capture deletions)
  git rm -rf --quiet . > /dev/null 2>&1 || true
}

extract_archive_into_public_repo() {
  echo "Extracting archive from HEAD..."
  # --worktree-attributes: reads export-ignore from working tree .gitattributes
  # (works even if the .gitattributes update isn't committed yet)
  git -C "${THORG_ROOT}" archive --worktree-attributes HEAD | tar -x -C "${PUBLIC_REPO_DIR}"
}

commit_and_tag() {
  local version="$1"
  local source_sha
  source_sha="$(git -C "${THORG_ROOT}" rev-parse --short HEAD)"

  cd "${PUBLIC_REPO_DIR}"
  git add -A

  if git diff --cached --quiet; then
    echo "No changes from previous snapshot. Nothing to commit."
    exit 0
  fi

  git commit -m "$(cat <<EOF
Release ${version}

Source snapshot from thorg-root @ ${source_sha}
EOF
  )"
  git tag "${version}"

  echo "Created commit and tag [${version}]."
}

main "$@"
