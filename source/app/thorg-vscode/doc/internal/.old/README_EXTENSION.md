Extension is going to talk to thorg-server. For now this isn't ready for releasing to the public as we need to run the server manually ourselves in the terminal.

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
