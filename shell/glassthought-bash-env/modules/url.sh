# Encodes a URL for use in a browser.
#
# Example: url.encode_url_for_browser 'http://localhost:7567/dev/open-in/intellij?path=${THORG_ROOT:?}/source/app/thorg-vscode/build.sh'
url.encode_url_for_browser() {
  local raw_url="${1:?raw-url}"

  # Extract the base URL and the query string
  local base_url="${raw_url%%\?*}"
  local query_string="${raw_url#*\?}"

  # Initialize the encoded query string
  local encoded_query_string=""

  # Split the query string into parameters
  IFS='&' read -r -a params <<< "$query_string"
  for param in "${params[@]}"; do
      # Split each parameter into key and value
      local key="${param%%=*}"
      local value="${param#*=}"
      # URL-encode the value using jq
      local encoded_value=$(echo -n "$value" | jq -sRr @uri)
      # Append to the encoded query string
      encoded_query_string+="${key}=${encoded_value}&"
  done
  # Remove the trailing '&' from the encoded query string
  encoded_query_string="${encoded_query_string%&}"

  # Combine the base URL and the encoded query string
  local encoded_url="${base_url}?${encoded_query_string}"

  # Output the encoded URL
  echo "$encoded_url"
}
export -f url.encode_url_for_browser
