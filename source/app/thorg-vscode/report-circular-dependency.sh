main() {
  mkdir -p .out

  echo ""
  cli.ask_yes_no "Do you want to run 'npm run clean' && 'npm run compile' prior to generating the circular dependency report (this is required for up to date accurate data)?" && {
    eai2 npm run clean
    eai2 npm run compile
  }


  local out_file="./.out/circular-dependency-report.txt"

  npx madge --circular --extensions ts . | tee "${out_file:?}"

  echo.dim "Above report is from command=[npx madge --circular --extensions ts .] The STDOUT was also piped into [${out_file:?}]" >&2
}
main "${@}" || exit 1



