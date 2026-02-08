Runs the given command at the current directory (in ${GT_SANDBOX} directory tree).

If the command is successful, it will:
- Generate MESSAGE in Markdown format with: 
  - Output of the command. 
  - What command was ran.
  - A way to reproduce the command with the change (snapshot of commit).
  - Optionally the code file content that was used.
- Commit the changes with $MESSAGE.
- Copy the $MESSAGE to clipboard so that it can easily be added into a note. 

### Example output
Here is an example of generated code example [Simple usage of CoRoutines with IO Dispatcher](http://www.glassthought.com/notes/qmidi5doy8k9cic1ive9biq) (all content besides 'About' section is generated).

Notice how in this example there is a section `### Command to reproduce`

Which contains the few commands to check out that particular commit and run the command again: 
```bash
gt.sandbox.checkout.commit 1fc85e0 \
&& cd "${GT_SANDBOX_REPO}" \
&& cmd.run.announce "./gradlew run"
```

### Use case
Sandbox code and make it reproducible for later examples. Automate the process of creating code examples. 

### Optional Env variables.
- `GT_SNAPSHOT_OPTIONAL_CODE_FILE_TO_INCLUDE_IN_MSG` - optional code file content to include in the commit message as well as in the copy announce message. NOTE: this will be cleared when the command is done.
