Generate output from some template file.

### Details
Export your env variables that you want to use within template prior to calling this method .

Within template, you can you use variables like this: ${VAR_NAME}

### Required Arguments
1. `template_file` - Path to the template file.

### As example if we were to run
```bash
export VAR_NAME="Hello template user!" && templatize_relaxed_shell_syntax $GT_BASH_ENV/help/templatize_relaxed_shell_syntax.md
```

We would see that `$VAR_NAME` is replaced with `Hello template user!` in the output. 

