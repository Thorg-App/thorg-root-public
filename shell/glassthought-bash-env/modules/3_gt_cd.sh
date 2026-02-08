cd.GIT_REPOS(){
  mkdir -p "${GIT_REPOS:?}" || throw "Failed to mkdir -p ${GIT_REPOS:?}"

  cd "${GIT_REPOS:?}" || throw "Failed to cd to ${GIT_REPOS:?}"
}

gt.init.glassthought-sandbox() {
  eai cd.GIT_REPOS

  print.green "Cloning glassthought-sandbox repo... "
  echo "(this may take a while)"

  ei git clone https://github.com/nickolay-kondratyev/glassthought-sandbox.git
}

cd.glassthought.sandbox() {
  if [[ ! -d "${GT_SANDBOX_REPO}" ]]; then
    echo "Directory GT_SANDBOX_REPO=[${GT_SANDBOX_REPO}] does NOT exists. Will attempt to initialize glassthought repos."

    eai gt.init.glassthought-sandbox
  fi

  eai cd "$GIT_REPOS/glassthought-sandbox"
}
export -f cd.glassthought.sandbox

_cd.glassthought.sandbox.checkout-branch-arg1(){
  local branch_name
  branch_name="${1:?branch_name}"

  eai cd.glassthought.sandbox
  eai git checkout "${branch_name:?}"
  eai git pull origin "${branch_name:?}"

  echo ""
  echo "--------------------------------------------------------------------------------"
  brew_install_if_missing mdcat
  mdcat "README.md"
}

cd.glassthought.sandbox.checkout.kotlin-branch(){
  _cd.glassthought.sandbox.checkout-branch-arg1 kotlin
}

cd.glassthought.sandbox.checkout.bash-branch(){
  _cd.glassthought.sandbox.checkout-branch-arg1 bash
}

cd.gt.sandbox() {
  cd.glassthought.sandbox || return 1
}
export -f cd.gt.sandbox

cd.gt.sandbox.last-modified() {
  cd.glassthought.sandbox || return 1

  cd.last-changed-dir || return 1
}
export -f cd.gt.sandbox
