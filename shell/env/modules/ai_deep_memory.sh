# Function: ai_deep_memory.generate
#
# Description:
#   Generates a markdown table of deep memory file pointers by scanning a source
#   directory for markdown files with 'desc' front matter field. Creates a formatted
#   table with file paths and descriptions wrapped in deep_memory_pointers tags.
#
# Parameters:
#   source_dir (required) - Directory containing markdown files with deep memory descriptions.
#                          Each markdown file should have a 'desc' field in YAML front matter.
#   destination_file (required) - Path to output markdown file. Parent directory must exist.
#
# Example Usage:
#   ai_deep_memory.generate \
#     "${THORG_ROOT}/ai_input/conditionally_loaded_memory/deep" \
#     "${THORG_ROOT}/ai_input/conditionally_loaded_memory/generated/9_generated_pointers_to_deep_memories.md"
#
# Dependencies:
#   - fd: File finder utility
#   - md.front_matter.as_json: Extracts YAML front matter from markdown files
#   - jq.verify_field_exists: Validates JSON has required field
#   - jq: JSON processor
#
# Optional flags:
#  --skip-description: If provided, the description of deep memories will be omitted,
#                      this is useful for generating just the table, structure for
#                      when we already provided description of deep memories at
#                      higher level.
#
# Throws:
#   - If source_dir does not exist or is not a directory
#   - If source_dir is not readable
#   - If destination parent directory does not exist
#   - If markdown files are missing 'desc' field in front matter
#   - If pipeline fails to generate output file
ai_deep_memory.generate() {
  echo.func "${@}"  # Standard tracing pattern - MUST be first line

  args.throw.if_unknown_flags "--skip-description" "${@}"
  local should_skip_description shift_count
  args.put__named_flag_value "--skip-description" should_skip_description "${@}"
  args.put__named_flags_count shift_count "${@}"
  shift "${shift_count:?}"


  local source_dir="${1:?Source directory is required}"
  local destination_file="${2:?Destination file is required}"

  # Validate source directory
  [[ ! -d "${source_dir}" ]] && throw "Source directory does not exist: [${source_dir}]"
  [[ ! -r "${source_dir}" ]] && throw "Source directory is not readable: [${source_dir}]"

  # Validate destination parent directory exists
  [[ ! -d "$(dirname "${destination_file}")" ]] && throw "Destination parent directory does not exist: [$(dirname "${destination_file}")]"

  # Generate deep memory pointers table
  {
    echo "<deep_memory_pointers>"
    if is_not_true "${should_skip_description}"; then
      echo "## DEEP MEMORIES TO READ - WHEN NEEDED"
      echo ""
      echo "- READ_AS_NEEDED: These are pointer to deeper memory files that you should read when the need arises."
      echo "- KEEP_MEMORY_UP_TO_DATE: IF you are making modifications to areas of the code that relates to the description of a deep memory, THEN: You MUST update the relevant deep memory file."
    fi
    
    local deep_memories
    deep_memories="$(fd -t f . "${source_dir}")"
    
    echo.log "DEEP memory files:"
    echo.log "${deep_memories:?}"
    
    echo ""
    echo "| File | Description |"
    echo "|------|-------------|"
    echo "${deep_memories:?}" \
      | md.front_matter.as_json \
      | jq.verify_field_exists desc \
      | jq -r '"| \(._file) | \(.desc) |"'
    echo ""
    echo "</deep_memory_pointers>"
  } > "${destination_file}"

  # CRITICAL: Validate output was created successfully (fail-fast with clear error)
  [[ ! -f "${destination_file}" ]] && throw "Failed to generate output file at [${destination_file}]"
  [[ ! -s "${destination_file}" ]] && throw "Generated file is empty at [${destination_file}]"

  echo.green "Done with generation of [$(basename "${destination_file}")]"

  echo "Remember to regenerate any CLAUDE.generate.sh that are needed for regeneration."
}

export -f ai_deep_memory.generate
