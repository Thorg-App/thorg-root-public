## Note
[Thorg VScode Extension](thorg://notes/ps9q4iuoq90ar1cfw79q6vc)

## Original readme can be found at
README_ORIGINAL.md

## Layers:

- [thorg-vscode/src](thorg://notes/9qcsxmfrt5s0jhg6rtk68ts) - top level VSCode extension layer.
- [thorg-vscode/webview](thorg://notes/zj6ij4bcx2daa04tr8anepk) - for custom thorg views for VSCode.
- [thorg-presentation](thorg://notes/gcedt30foyug3okyaww9hrh) - view specific, VSCode agnostic layer.
- [thorg-core-ts](thorg://notes/d9etxd0vu3b751semvn8spw) - core TypeScript library, but was not able to be pushed to Kotlin. (Can include NodeJS).
- [thorg-core-shared-ts](thorg://notes/rr7j9194x4hacthmny8utld) - core TypeScript library can be referenced by view code (No NodeJS dependencies).

## Test Setup
[Test setup](./test_setup.md)

## Hot Reload
[hot_reload_watch_changes](hot_reload_watch_changes.md)

## Highlighted Scripts
### run.sh
`./run.sh` - compiles, opens code with thorg-vscode as development path.

### RevPatch Version & Build & Install & Open VSCode
```bash
./dev_rev_patch_build_install_commit.sh
```

This one is mainly used during development to make sure we see that we are working with the version we expect.

### Build & Install
To both build and install into VSCode:
```bash
./build_install.sh
```


