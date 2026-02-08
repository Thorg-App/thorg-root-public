# https://gitlab.com/vintrin/thorg-root
export GITLAB_PROJECT_ID_THORG_ROOT=42443740

_gitlab.code_search_link(){
  project_id="${1:?project_id, Eg: ${GITLAB_PROJECT_ID_THORG_ROOT:?} is thorg-root id}"
  search_term="${2:?search_term, Eg: 'pgk07rsl6qsjgbzlow6etgk'}"

  echo "https://gitlab.com/search?search=${search_term:?}&project_id=${project_id:?}"
}

gitlab.thorg-root.code_search_link(){
  search_term="${1:?search_term, Eg: 'pgk07rsl6qsjgbzlow6etgk'}"


  _gitlab.code_search_link "${GITLAB_PROJECT_ID_THORG_ROOT:?}" "${search_term:?}"
}
