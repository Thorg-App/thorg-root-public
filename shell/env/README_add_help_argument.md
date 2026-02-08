#### Adding `--help` support

Add the following at the beginning of your added function.

```bash
th.if_help_display_doc_and_stop "$1"
```

Which will check if the first argument is `--help`. 
IF the first argument is `--help`:
- It will display the function's documentation if it is.
  - The documentation is expected to be in ${THORG_ROOT:?}/help/<function_name>.md file.
- It will then stop the script using interrupt.

Here is how it looks in a function:
```bash
th.example_using_help(){
  th.if_help_display_doc_and_stop "${1}"

  echo "This is the main part of function."
}
```

