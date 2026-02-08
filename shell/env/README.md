### Installation
`thorg-env.sh` is the file you want to source from your ./bashrc file.

You will need to set THORG_ROOT environment variable to 'thorg-root'.

Along the lines of 
```bash
export THORG_ROOT="/usr/local/workplace/thorg-root"
source "${THORG_ROOT:?}/shell/env/thorg-env.sh"
```

### Adding new functions
- [README_add_help_argument.md](README_add_help_argument.md)
