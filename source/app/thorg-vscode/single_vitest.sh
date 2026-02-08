# @AnchorPoint("anchor_point.UXGpeSgnpPR2edfTDkbjbIaw")
main() {
  local test_file="${1:?test_file}"

  npx vitest --config ./vitest.intellij.test.config.mts --run "${test_file:?}"
}

main "${@}" || exit 1
