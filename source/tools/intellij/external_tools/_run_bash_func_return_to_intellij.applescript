(*
  ExecuteInTerminal.applescript
  -----------------------------
  Purpose:
    - Accept a shell command (or command with arguments) as input.
    - Run the command in the currently active Terminal window.
    - Return focus to IntelliJ after executing the command.

  Usage:
    - The first argument (and any subsequent ones) will be properly quoted and concatenated.
*)

on run argv
  if (count of argv) = 0 then error "Missing shell command argument" number -128

  -- Quote each argument to safely handle spaces/special characters.
  set quotedArgs to {}
  repeat with arg in argv
    set end of quotedArgs to quoted form of arg
  end repeat
  set argString to my joinList(quotedArgs, " ")

  tell application "Terminal"
    activate
    -- Clear the current line with Ctrl+U before executing the command
    do script (ASCII character 21) in front window without newline
    -- Execute the provided command in the front window.
    do script argString in front window
  end tell

  -- Bring IntelliJ back to focus.
  tell application "IntelliJ IDEA"
    activate
  end tell
end run

(*
  joinList: Joins a list of items into a single text string, separated by the given delimiter.
  Why: To abstract the complexity of constructing the shell command.
*)
on joinList(theList, theDelimiter)
  set oldDelimiters to AppleScript's text item delimiters
  set AppleScript's text item delimiters to theDelimiter
  set theString to theList as text
  set AppleScript's text item delimiters to oldDelimiters
  return theString
end joinList
