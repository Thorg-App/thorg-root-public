# Run Single Test External Tool for IntelliJ

This external tool allows you to run a single Kotlin test directly from IntelliJ, executing it in Terminal using the `thorg_dev.kotlin_mp.run_single_test` function. It's designed to work across multiple projects.

## Features

- Runs the currently selected test file in Terminal
- Properly handles file paths with spaces and special characters
- Works across multiple projects
- Keeps focus in Terminal to show test results

## Setup in IntelliJ

This setup uses the `$THORG_ROOT` environment variable to locate the script, making it work across multiple projects:

1. Go to **Preferences** > **Tools** > **External Tools**
2. Click the **+** button to add a new tool
3. Configure as follows:
   - **Name**: Run Single Test (Stay in Terminal)
   - **Program**: `/bin/bash`
   - **Arguments**: `-c "osascript $THORG_ROOT/source/tools/intellij/external_tools/run_single_test/run_single_test_stay_at_terminal.applescript \"$FilePath$\""` 
   - **Working directory**: `$ProjectFileDir$`
   - Check "Synchronize files after execution"

4. Click **OK** to save

## Usage

1. Open a Kotlin test file in the editor or select it in the Project view
2. Right-click and select **External Tools** > **Run Single Test (Stay in Terminal)**
3. The test will run in Terminal and results will be displayed there

## Keyboard Shortcut (Optional)

For quicker access, you can assign a keyboard shortcut:

1. Go to **Preferences** > **Keymap**
2. Search for "Run Single Test (Stay in Terminal)" under **External Tools**
3. Right-click and select **Add Keyboard Shortcut**
4. Press your desired key combination (e.g., Ctrl+Shift+R)
5. Click **OK** to save

## Troubleshooting

If you encounter issues:

1. Make sure your Terminal has the necessary environment variables and functions loaded
2. Ensure that `$THORG_ROOT` is properly set in your Terminal environment
3. Try running the command manually in Terminal:
   ```bash
   thorg_dev.kotlin_mp.run_single_test "/path/to/your/test/file.kt"
   ```
4. Check that the path to the AppleScript in your External Tool configuration is correct 