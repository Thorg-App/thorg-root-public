# Scripts for [Notes Thorg App (https://notes.thorg.app)](thorg://notes/or5zzysl9agaczpxi1hg5mk)

# [How to Publish](thorg://notes/55455bokbfy6rcj7p82f9f3)
#
# @AnchorPoint("anchor_point.q9s5tnavHk1DxvXmKULLyoI8.E")
#
# --by-pass-validation: IF you want to by pass validation.
notes_thorg_app.full_publish_of_external_hierarchy(){
  ${THORG_ROOT:?}/shell/scripts/publish_external/full_publish.sh "${@}"
}
export -f notes_thorg_app.full_publish_of_external_hierarchy