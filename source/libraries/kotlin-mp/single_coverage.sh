source $THORG_ROOT/source/libraries/kotlin-mp/gradle_util.sh

coverage_main(){
  if [[ -z "${1}" ]]; then
    print.green "${FUNCNAME[0]}"
    echo ": Generates coverage report for the given project."
    echo ""
    echo "NO-OP. Example call:"
    echo.green "${FUNCNAME[0]} thorgGit"
    return 1
  fi
  local pkg_name="${1:?}"

  echo.green "${0}: Generating coverage report for ${pkg_name}"

  local out_file="/tmp/coverage_${pkg_name}.txt"

  # 'clean' is added since I have ran into cases where the
  # coverage report is not re-generated even though the source code
  # has changed. (Instead of running it stated that "Task :koverHtmlReport UP-TO-DATE")
  _gradle_runTask_teeOut "${pkg_name:?}:clean" "${out_file}" || return 1
  _gradle_runTask_teeOut "${pkg_name:?}:koverHtmlReport" "${out_file}" || return 1

  # If the tests fail the report file that we find should be failing tests,
  # If succeed should be coverage report.
  echo "Out file: ${out_file}"
  local report_file=$(cat "${out_file}" | grep -o "file://.*thorg-root.*index.html")
  echo.green "Report file: ${report_file}"
  open "${report_file}"
}

coverage_main ${1}

