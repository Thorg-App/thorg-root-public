# thorg_dev.url.create.open_in_intellij.for_file_path()
# Related to: [DevControllerOpenIn](thorg://notes/q3sehbe4jxljanbhcjql3xf)
#
# Description:
#   This function generates a URL that can be used to call the Thorg server's DevController to open a file
#   in IntelliJ IDEA. It first resolves the full path using environment variables (like `THORG_ROOT`), then
#   URL-encodes the file path and constructs a URL for opening the file.
#
#   The main use case is to generate URLs that can be embedded in mind maps or other tools, allowing users
#   to open specific files in their editor by simply clicking the link.
#
# Parameters:
#   $1 (required) - The file path to be opened. Environment variables like `${THORG_ROOT}` are allowed.
#                   Example: /usr/local/workplace/thorg-root/build.sh
#
# Example Usage:
#   # Assuming the environment variable `THORG_ROOT` is set to /usr/local/workplace/thorg-root
#   thorg_dev.url.create.open_in_intellij.for_file_path /usr/local/workplace/thorg-root/build.sh
#
#   Output:
#   http://localhost:7567/dev/open-in/intellij?path=%24%7BTHORG_ROOT%3A%3F%7D%2Fbuild.sh
#
# Usage in Mind Maps:
#   Use the generated URL in mind maps or other tools. Clicking the link will open the
#   specified file in IntelliJ.
#
# Notes:
#   - Currently, the function generates a URL for IntelliJ.
#     This can be extended to support other editors (like VSCode).
#   - The function relies on environment variables being set correctly.
thorg_dev.url.create.open_in_intellij.for_file_path(){
  local file="${1:?file eg: ${THORG_ROOT:?}/build.sh}"

  local env_var_replaced
  local url_encoded
  env_var_replaced="$(thorg_dev.path.get_fullpath_with_env_variable_replacement "${file:?}")"

  url_encoded="$(url.encode_url_for_browser http://localhost:7567/dev/open-in/intellij?path=${env_var_replaced:?})"

  echo "$url_encoded"
}

# Create anchor point url.
#
# Refer to [Anchor Point](thorg://notes/2qsy1nd578d1e9np9wmptxe)
thorg_dev.url.create.open_in_intellij.for_anchor_point(){
  local anchor_point="${1:?anchor_point idially a singly used UUID}"

  url_encoded="$(url.encode_url_for_browser thorg://dev/find-first-anchor-point-and-open-in/intellij?searchString=${anchor_point:?})"

  echo "$url_encoded"
}
