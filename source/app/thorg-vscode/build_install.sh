# Builds and installs the VSCode extension, then opens VSCode.
#
# Core logic (build + install) is in the gradle task buildAndInstall.
# This script adds the interactive parts (sleep + open VSCode).
main() {
  eai2 ./gradlew buildAndInstall

  echo ""
  echo "Opening VSCode in 2 seconds..."
  echo ""
  echo.bold "Reload VSCode to see the changes."

  sleep 2
  code --reuse-window
}

main "${@}" || exit 1
