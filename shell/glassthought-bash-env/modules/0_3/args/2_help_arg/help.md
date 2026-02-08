
### Example using help:
#### Part 1 
Place `help.md` in the same directory as your function code. 

#### Part 2
Place the usage of `args.if_help_display_and_stop "${@}"` at the start of your function. 
```
gt.example_using_help_v2(){
  args.if_help_display_and_stop "${@}"

  echo "This is the main part of function."
}
```
