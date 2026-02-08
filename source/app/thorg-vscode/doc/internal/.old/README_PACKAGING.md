Extension is going to talk to thorg-server. For now this isn't ready for releasing to the public as we need to run the server manually ourselves in the terminal.

## To install VSIX
### If you have command line 'code'
```
code --install-extension "${EXTENSION_VSIX_NAME}"
```
(More info in [Install Vsix Extension File](http://www.glassthought.com/notes/rccnh6vnp712zzr3886snot))

## Run the server

### Export env variable to point to workspace directory
Export `THORG_WORKSPACE_DIR` environment variable to point to directory that has your `dendron.yml` file.

```bash
# Setup
export THORG_WORKSPACE_DIR="/Users/nkondrat/dendron_ws"
```

Also note as of now our ThorgKernel expects your ThorgWorkspace to be a Git Directory itself.

### Run server
```bash
./thorg_server_run.sh
```
