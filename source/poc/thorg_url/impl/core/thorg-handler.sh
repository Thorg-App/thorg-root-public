#!/bin/zsh

# Log file for debugging
LOG_FILE="/tmp/thorg-handler.log"

# Get the URL passed by the AppleScript
URL="$1"

# Check if URL is provided
if [[ -z "$URL" ]]; then echo "$(date): Error - No URL provided" >> "$LOG_FILE" exit 1
fi

# Remove the 'thorg://' scheme
URL_PATH="${URL#thorg://}"

# URL-decode the URL_PATH
URL_PATH_DECODED="$(echo "$URL_PATH" | python3 -c "import sys, urllib.parse; print(urllib.parse.unquote(sys.stdin.read().strip()))")"

# Check if decoding was successful
if [[ -z "$URL_PATH_DECODED" ]]; then echo "$(date): Error - Decoded URL path is empty" >> "$LOG_FILE" exit 1
fi

# Construct the URL to forward to thorg-server
THORG_SERVER_URL="http://localhost:7567/${URL_PATH_DECODED}"

# Log the constructed URL
echo "$(date): Forwarding to $THORG_SERVER_URL" >> "$LOG_FILE"

# Forward the request to your thorg-server
curl -s -o /dev/null "$THORG_SERVER_URL" &

# Log completion
echo "$(date): Request sent" >> "$LOG_FILE"
