(*
  run_single_test_stay_at_terminal.applescript
  -------------------------------------------
  Purpose:
    - Get the current file path from IntelliJ
    - Run thorg_dev.kotlin_mp.run_single_test with the current file path
    - Keep focus in the Terminal after execution

  Usage:
    - Configure as an External Tool in IntelliJ
    - Set $FilePath$ as the parameter
*)

on run argv
  if (count of argv) = 0 then error "Missing file path argument" number -128

  set filePath to item 1 of argv

  tell application "Terminal"
    activate
    -- Clear the current line with Ctrl+U before executing the command
    do script (ASCII character 21) in front window without newline
    -- Execute the command directly in Terminal with proper quoting
    do script "thorg_dev.kotlin_mp.run_single_test " & quoted form of filePath in front window
  end tell
end run
