## Set Error Flags and ERR Trap

Enable strict error handling with
```bash
set -eEuo pipefail
```

And adds on `__error_handler__` TRAP that gives more context when errors happen 
prior to exiting.

### Usage:

In scripts where you want additional safety net against errors, add at the top of the script:

```bash
#!/usr/bin/env bash
__enable_bash_strict_mode__
```

### Flags Explanation

- **`set -e`**: Exit on any command failure
- **`set -E`**: Inherit ERR trap in functions and subshells
- **`set -u`**: Exit on undefined variable usage
- **`set -o pipefail`**: Exit on any failure in a pipeline

### Note

⚠️ **Strict mode is NOT perfect. It is NOT foolproof** ⚠️

But in most cases it's better than nothing and should work as a safety net for scripts.
[Strict Mode](http://www.glassthought.com/notes/jidsr4wwuyq8lc1111h12tv) one of the main gotchas of strict mode is that `set -e` does not trigger in some cases, see [❌ Checking for failure/success, even up the chain prevents 'set -e' from triggering.❌](http://www.glassthought.com/notes/ky002a6l89dheo9p5hs4b7m)