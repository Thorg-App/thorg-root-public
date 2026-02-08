### Note 
[eai (execute announce or interrupt)](thorg://notes/o7jnsfch02wov64wjwn9gra)

### Name
`execute_announce_or_interrupt` typically used with `eai` alias.

### Description
The `execute_announce_or_interrupt` function is used to execute a command and announce it before executing it. If the command fails, it will interrupt the process.
    

### Gotchas
#### Splits quotes arguments
If you pass a string that is quotes and has a space right now eai will split that string.

Illustrated with Example script:
```bash
foo() {
  echo "arg1=$1, arg2=$2"
}
export -f foo

main() {
  eai foo "arg1-val" "arg2-val"
  eai foo "arg1-val-a arg1-val-b"
}

main "${@}" || exit 1
```

Which will have output:
```txt
> foo arg1-val arg2-val (ROOT_PID:52636, BASHPID:52636)
arg1=arg1-val, arg2=arg2-val

> foo arg1-val-a arg1-val-b (ROOT_PID:52636, BASHPID:52636)
arg1=arg1-val-a, arg2=arg1-val-b
```

Notice how even though in second case we wanted to pass the whole string as one argument, it was split into two arguments.
