# gt_filter_commands_by_egrep_choose_with_fzf_run Function Documentation

## Description

The `gt_filter_commands_by_egrep_choose_with_fzf_run` function filters available shell commands using a provided egrep expression, allows the user to select a command using `fzf`, and then runs the selected command with any additional  arguments provided.

## Parameters

- **$1 - egrep filter (required):**
    - The egrep expression to filter available commands.

- **$@ - Additional arguments (optional):**
    - Arguments to pass to the selected command.

## Behavior

- The function generates a list of available commands, filters them using the provided egrep expression, and then presents the filtered list to the user for selection using `fzf`.
- The selected command is written to a temporary file, including any additional arguments provided.
- Temporary file is sourced to run the selected command.

## Expected Usage

The expected usage of this function is through the creation of shorthand aliases. For example:

```bash
# Create an alias to filter commands starting with "thorg" or "asgard"
alias st='gt_filter_commands_by_egrep_choose_with_fzf_run "^thorg|^asgard"'
```
