## Initial setup of Thorg Root.
### Clone

**Windows only:** Enable Developer Mode first (Settings → Update & Security → For developers → Developer Mode). This allows Git to create symlinks without admin privileges.

```bash
# -c core.symlinks=true: Required for Windows to create actual symlinks instead of text files.
# On Unix this is the default behavior, but the flag is harmless.
git clone -c core.symlinks=true git@gitlab.com:thorg/thorg-root.git
```

### Export THORG_ROOT
In you `./bashrc` per [Terminal Setup](http://localhost:7567/notes/nrxyh1ws8i10erj5wv34qoc) we use BASH.

Export the path to `THORG_ROOT` as that points to where you extracted the thorg-root. 
```bash
export THORG_ROOT=/usr/local/workplace/thorg-root
```

### Run init.sh (to initialize the submodules)
In $THORG_ROOT run the following command:
```bash
./init.sh
```

This will initialize the submodules.

### Thorg shell environment setup
Refer to [thorg_bash_env.md](./thorg_bash_env.md)

