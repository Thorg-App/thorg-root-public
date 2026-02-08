
# [CLAUDE.md](thorg://notes/xrbquznprwh7skyk7bhuanl)
#
# Generates CLAUDE.md from references in CLAUDE.includes, CLAUDE.includes
# uses shell style variables for expansion.
#
# Reason: @import syntax did not work well in the context of an ancestor CLAUDE.md
# claude ended up getting just the file references without expansion
# so it missed context from THORG_ROOT that had syntax like
# @ai_input/auto_load_memory/high_level.md.
#
# Hence, to KISS on Claude and rely less on its parsing, we will generate CLAUDE.md
# by ourselves by expanding the includes file here.
#
#
# INPUT: Top directory where CLAUDE.includes is located and where we will generate CLAUDE.md.
#
# Requirements:
# $DIRECTORY/CLAUDE.includes - file with includes to expand.
#
# Optional:
# $DIRECTORY/ai_input/memory/deep - if exists, deep memory pointers will be generated.
#    More on this in [Deep Memory](thorg://notes/366ajehng4haifz7x4y8c0s)
#
# @AnchorPoint("anchor_point.HvxgMIS5ce1c0SFp6Q6lzdeV.E")
claude_md.generate(){
  echo.func "${@}"

  local dir="${1:?dir}"

  vintrin_env_required

  cdi "${dir:?}"

  local is_thorg_root="${FALSE:?}"
  if are_equal "${dir}" "${THORG_ROOT}"; then
    is_thorg_root="${TRUE:?}"
    echo.log "[claude_md.generate]: Detected dir as THORG_ROOT"
  else
    echo.log "[claude_md.generate]: Detected dir as NOT THORG_ROOT"
  fi

  local deep_memory_flags
  deep_memory_flags=()
  if is_not_true "${is_thorg_root:?}"; then
    deep_memory_flags+=("--skip-description")
  fi
    	
  # Handle deep memory pointers generation
  #
  # [Deep Memory](thorg://notes/366ajehng4haifz7x4y8c0s)
  # anchor_point.DQazSWddSkAFJGYcszeLHRN8.E
  local deep_memory_source="${dir:?}/ai_input/memory/deep"
  local deep_memory_pointer_file="${dir:?}/ai_input/memory/auto_load/9_generated_pointers_to_deep_memories.md"
  if [[ -d "${deep_memory_source:?}" ]]; then
  	ai_deep_memory.generate "${deep_memory_flags[@]}" "${deep_memory_source:?}" "${deep_memory_pointer_file:?}"
  else
    if [[ -f "${deep_memory_pointer_file:?}" ]]; then
      eai2 rm "${deep_memory_pointer_file:?}"
    fi
  fi

  # Now handle CLAUDE.md generation.
  cat ${dir:?}/CLAUDE.includes \
  | filter_out.empty_lines \
  | env_var.expand_strict \
  | cat.with_file_name \
  > ${dir:?}/CLAUDE.md
}
export -f claude_md.generate


# Created: 11/28/25
claude_md.generate.all_thorg() {
  ei2 ticket_help_for_claude_md > "${THORG_ROOT:?}"/ai_input/memory/auto_load/5_ticket_usage.md

  claude_md.generate "${THORG_ROOT:?}"
  claude_md.generate "${THORG_KOTLIN_MP_ROOT}"
  claude_md.generate "${THORG_VSCODE_ROOT}"
}
export -f claude_md.generate.all_thorg
