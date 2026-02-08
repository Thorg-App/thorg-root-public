# created: 2025-11-21
#
# vintrin_env_required: throws if vintrin-env is not present.
vintrin_env_required() {
  # -z: returns true when value is empty.
  if [[ -z "${VINTRIN_ENV:-}" ]]; then
    throw "[VINTRIN_ENV] is required to run this function/script. Reach out to Nickolay to learn more of this."
  fi
}
export -f vintrin_env_required
