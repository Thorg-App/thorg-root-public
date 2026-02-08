if [[ -z "${GIT_REPOS}" ]]; then
  # logInfo "GIT_REPOS is not set (You can set it prior to sourcing). Setting to default value of $HOME/git_repos"
  export GIT_REPOS="$HOME/git_repos"
  mkdir -p "$GIT_REPOS"
fi

export GT_SANDBOX_REPO="${GIT_REPOS:?}/glassthought-sandbox"
export GT_SANDBOX="$GT_SANDBOX_REPO"

# GT_SAY_ENABLED: Default to $TRUE.
#
# Set in your ENV, before or after source to override.
if [[ -z "${GT_SAY_ENABLED:-}" ]]; then
  export GT_SAY_ENABLED="${TRUE:?}"
fi

# Directory for keeping templates that are used by glassthought-bash-env
export GT_TEMPLATES="${GT_BASH_ENV:?}/templates"
