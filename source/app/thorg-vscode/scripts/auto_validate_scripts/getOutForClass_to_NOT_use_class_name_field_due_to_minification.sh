#!/usr/bin/env bash
# __enable_bash_strict_mode__

# [getOutForClass_to_NOT_use_class_name_field_due_to_minification](thorg://notes/f6t9aqd5m0m65qvbgvd8gab)
# @AnchorPoint("anchor_point.PEYKmON0IoDErIIWgBPUlcoW.E")
main() {
  cdi "${THORG_VSCODE_ROOT:?}"

  local regex='outFactory\.getOutForClass\([^)]*\.name[^)]*\)'
  rg "${regex:?}" && {
    throw "[getOutForClass used class name field]: Found entries that use class field .name as outFactory.getOutForClass. These entries will get minified hiding away the actual class in logs. See more info at [getOutForClass_to_NOT_use_class_name_field_due_to_minification](thorg://notes/f6t9aqd5m0m65qvbgvd8gab) and see issues in above output or re-run [rg ${regex:?}]"
  }
}

main "${@}"
