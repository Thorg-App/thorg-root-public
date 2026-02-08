#!/usr/bin/env bash
__enable_bash_strict_mode__

AUTO_VALIDATE_SCRIPTS_DIR=${THORG_VSCODE_ROOT:?}/scripts/auto_validate_scripts
# [auto_validate.sh](thorg://notes/age1jey5e2yp5gfek29qd04)
#
# @AnchorPoint("anchor_point.L3PIBHANLGQ7mtzDXdBNZ1se.E")
main() {
  eai2 ${AUTO_VALIDATE_SCRIPTS_DIR:?}/getOutForClass_to_NOT_use_class_name_field_due_to_minification.sh
  
}

main "${@}"
