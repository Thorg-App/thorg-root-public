# Function: filter.after
#
# Purpose:
# This function reads input from stdin and filters all lines starting from
# (and including) the first line that matches a given pattern. It outputs
# everything from the match onward.
#
# Usage:
# filter.after <pattern>
#
# Arguments:
# - <pattern>: A required regular expression pattern. The function starts
#   outputting lines from the first line that matches this pattern, including
#   the matching line itself.
#
# Input:
# - A stream of text passed through stdin.
#
# Output:
# - Prints all lines starting from the first match to the end of the input stream.
# - If no match is found, no output is produced.
#
# Example Usage:
# echo -e "line 1\nline 2\nstart\nline 4" | filter.after "start"
#
# Output:
# start
# line 4
#
# Implementation:
filter.after() {
  local pattern="${1:?pattern is required}"
  # Read input from stdin, find the first match, and print all lines after (including the match)
  gnu_awk "/$pattern/ {found=1} found"
}
export -f filter.after


# Function: filter.before
#
# Purpose:
# This function reads input from stdin and outputs all lines *up to and including* the
# first line that matches a given pattern. Once a match is found, it stops processing further lines.
#
# Usage:
# filter.before <pattern>
#
# Arguments:
# - <pattern>: A required regular expression pattern. The function will print all lines
#   until and including the first line that matches this pattern.
#
# Input:
# - A stream of text passed through stdin.
#
# Output:
# - Prints all lines up to the first match (including the matching line itself).
#   If no match is found, it outputs all lines.
#
# Example Usage:
# echo -e "line 1\nline 2\nstart\nline 4" | filter.before "start"
#
# Output:
# line 1
# line 2
# start
#
# Implementation:
filter.before() {
  local pattern="${1:?pattern is required}"
  # Store all input into a variable
  local input
  input=$(cat)

  # Output lines until and including the first match, then quit
  echo "$input" | gnu_awk "/$pattern/ {print; exit} {print}"
}
export -f filter.before
