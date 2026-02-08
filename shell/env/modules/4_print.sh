# Colors for printing stuff out
# https://unix.stackexchange.com/a/269085/364768
export color_red=$(tput setaf 1)
export color_green=$(tput setaf 2)
export color_yellow=$(tput setaf 3)
export color_blue=$(tput setaf 4)
export color_reset=$(tput sgr0)


print.green(){
  echo -n "${color_green}${@}${color_reset}"
}
export -f print.green

print.red(){
  echo -n "${color_red}${@}${color_reset}"
}
export -f print.red

print.blue(){
  echo -n "${color_blue}${@}${color_reset}"
}
export -f print.blue

print.yellow(){
  echo -n "${color_yellow}${@}${color_reset}"
}
export -f print.yellow

print.plain(){
  echo -n "${@}"
}
export -f print.plain

println.plain(){
  echo "${@}"
}
export -f println.plain

println.green(){
  echo "${color_green}${@}${color_reset}"
}
export -f println.green

println.blue(){
  echo "${color_blue}${@}${color_reset}"
}
export -f println.blue

println.yellow(){
  echo "${color_yellow}${@}${color_reset}"
}
export -f println.yellow

println.red(){
  echo "${color_red}${@}${color_reset}"
}
export -f println.red

echo.red() {
  println.red "${@}"
}
export -f echo.red

echo.green() {
  println.green "${@}"
}
export -f echo.green

echo.blue() {
  println.blue "${@}"
}
export -f echo.blue

echo.yellow() {
  println.yellow "${@}"
}
export -f echo.yellow
