### Pre-requisites
- Use bash 5.x+ per [Terminal Setup](http://localhost:7567/notes/nrxyh1ws8i10erj5wv34qoc) we use BASH.
- ./init.sh at [Thorg Root (Main Mono Repo)](http://localhost:7567/notes/vtu0a5wqpqg5yccz6hudef1) has been run.

### How to set up thorg bash environment
Add the following to your ~/.bashrc:

```bash
export THORG_ROOT=/path/to/your/thorg-root
source "$THORG_ROOT/source_me.sh"
```

Restart your BASH session (or source ~/.bashrc) to apply the changes.

#### Test the bash environment setup
Run the following commands:

```
mac> eai2 echo hi
```

Should see something like:
```
mac> eai2 echo hi
> echo hi (ROOT_PID:55140, BASHPID:55140)
hi
Successfully completed: [echo hi] (ROOT_PID:55140, BASHPID:55140)
```



