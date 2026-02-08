on open location this_URL
-- Get the home directory path
set homePath to POSIX path of (path to home folder)
-- Build the path to the thorg-handler.sh script
set scriptPath to homePath & ".thorg/bin/thorg-handler.sh"
-- Properly escape and pass the thorg:// URL to the shell script
do shell script quoted form of scriptPath & " " & quoted form of (this_URL as string) & " &> /tmp/thorg-handler.log &"
end open location
