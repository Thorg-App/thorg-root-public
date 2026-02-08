main() {
  local start_dir="${PWD:?}"
  export CSS_DIR=$THORG_ROOT/dendron_notes_external/css

  # Build
  cdi "${CSS_DIR:?}"
  eai2 npm install
  eai2 npm run sass

  local dest_css="$THORG_ROOT/dendron_notes_external/custom.css"
  eai2 rm "${dest_css:?}"
  eai2 cp $THORG_ROOT/dendron_notes_external/css/custom_generated.css "${dest_css:?}"

  cdi "${start_dir:?}"
}

main "${@}" || exit 1
