This template is for creation of [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j) which will use the thorg workspace at `$THORG_ROOT/dendron_notes`

Will use SHELL style templating, as we already have that in our environment.

#### How to use this file:
```bash
_templatize_relaxed_shell_syntax ${THORG_SERVER:?}/data/template/ThorgBackendConfig/ThorgBackendConfig.template.json > $WHERE_TO_WRITE
```

