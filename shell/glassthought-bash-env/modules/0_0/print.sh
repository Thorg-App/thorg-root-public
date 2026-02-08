# 0_0: Must be PURE BASH no dependencies.

# Colors for printing stuff out
# https://unix.stackexchange.com/a/269085/364768
export color_red=$'\e[31m'
export color_green=$'\e[32m'
export color_yellow=$'\e[33m'
export color_blue=$'\e[34m'
export color_purple=$'\e[35m'
export color_cyan=$'\e[36m'
export color_reset=$'\e[0m'

# Underline controls
export underline_on=$'\e[4m'
export underline_off=$'\e[24m'

# Uppercase aliases
export COLOR_GREEN=$'\e[32m'
export COLOR_YELLOW=$'\e[33m'
export COLOR_RESET=$'\e[0m'
export _FORMAT_RESET=$'\e[0m'

export UNDERLINE_ON=$'\e[4m'
export UNDERLINE_OFF=$'\e[24m'

# Text styles
export style_dim=$'\e[2m'
export style_bold=$'\e[1m'
export style_italic=$'\e[3m'
export style_underline=$'\e[4m'

declare_print_funcs(){
  declare -A map_style_to_styleVal

  map_style_to_styleVal["red"]="${color_red:?}"
  map_style_to_styleVal["green"]="${color_green:?}"
  map_style_to_styleVal["yellow"]="${color_yellow:?}"
  map_style_to_styleVal["blue"]="${color_blue:?}"
  map_style_to_styleVal["purple"]="${color_purple:?}"
  map_style_to_styleVal["cyan"]="${color_cyan:?}"

  map_style_to_styleVal["bold"]="${style_bold:?}"
  map_style_to_styleVal["dim"]="${style_dim:?}"
  # Seems to be a problem with italic style on linux
  map_style_to_styleVal["italic"]="${style_italic:-""}"
  map_style_to_styleVal["underline"]="${style_underline:?}"

  for style in "${!map_style_to_styleVal[@]}"; do
    local style_val="${map_style_to_styleVal[$style]}"

    eval "echo_${style}() {
      echo -e \"${style_val}\${@}${color_reset}\"
    }
    export -f echo_${style}

    echo.${style}() {
      echo_${style} \"\${@}\"
    }
    export -f echo.${style}

    echo_error_${style}() {
      echo -e \"${style_val}\${@}${color_reset}\" >&2
    }
    export -f echo_error_${style}

    echo.error.${style}() {
      echo_error_${style} \"\${@}\"
    }
    export -f echo.error.${style}

    print_${style}() {
      echo -en \"${style_val}\${@}${color_reset}\"
    }
    export -f print_${style}

    print.${style}() {
      print_${style} \"\${@}\"
    }
    export -f print.${style}
    "
  done
}
declare_print_funcs


declare_stacked_print_funcs(){
  declare -A map_style_to_styleVal

  map_style_to_styleVal["dim.bold"]="${style_dim:?}${style_bold:?}"
  map_style_to_styleVal["dim.green"]="${style_dim:?}${color_green:?}"

  for style in "${!map_style_to_styleVal[@]}"; do
    local style_val="${map_style_to_styleVal[$style]}"

    eval "

    echo.${style}() {
      echo -e \"${style_val}\${@}${color_reset}\"
    }
    export -f echo.${style}

    echo.error.${style}() {
      echo -e \"${style_val}\${@}${color_reset}\" >&2
    }
    export -f echo.error.${style}

    print.${style}() {
      echo -en \"${style_val}\${@}${color_reset}\"
    }
    export -f print.${style}
    "
  done
}
declare_stacked_print_funcs


print.plain() {
  echo -n "${@}"
}
export -f print.plain

echo.plain() {
  echo "${@}"
}
export -f echo.plain

