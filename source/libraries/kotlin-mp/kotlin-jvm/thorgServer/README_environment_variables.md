## Required Environment Variables

## Optional Environment Variables

### THORG_SERVER_PORT (optional)

- Default: 7567
- Description: Port to run the server on.
- Example: `export THORG_SERVER_PORT=8085`

### THORG_WORKSPACE_DIR (optional)

- Description: Directory where thorg workspace is located. (same as Dendron workspace)
- Example: `export THORG_WORKSPACE_DIR=/Users/username/dendron_workspace`
- Implementation: Our dev shell scripts will respect this variable when you start the server for convenience. However, the
  thorg-server main now expects the workspace as an argument. 
