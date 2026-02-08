---
desc: How to run thorg-server (separately from visual studio code).
---

Thorg server contains the core logic of Thorg.

To run thorg-server in CLI we will need to provide configuration that points to a valid thorg workspace.

### Prepare configuration file: THORG_SERVER_DEV_CONFIG_FILE
We will need this env variable: [THORG_SERVER_DEV_CONFIG_FILE](thorg://notes/cd8oejuuqgxgmz1vp1hlj8d) to point to a valid configuration file.

To preparate valid configuration file we COPY take the following file 

```txt
${THORG_KOTLIN_MP_ROOT:?}/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/setup/startup/factory/nonMicronaut/thorg-backend-config-valid.json
```

And replace the `startup.workspacePath` to point to a valid Thorg workspace.

Example valid value for `startup.workspacePath` is `${THORG_ROOT}/dendron_notes`.

Once we replaced the `startup.workspacePath` with valid thorg workspace we are ready to use this file path as the value for `THORG_SERVER_DEV_CONFIG_FILE` environment variable.

### THORG_SERVER_PORT & MICRONAUT_SERVER_PORT
`THORG_SERVER_PORT` - is the environment variable that will determine the server port that thorg server will use. The script that we are going to run (thorgServer/run.sh) will look at `THORG_SERVER_PORT` to set the `MICRONAUT_SERVER_PORT` which tells micronaut which port to start on. 

Typically, we set it to 7567 ([Default Thorg server port: 7567](thorg://notes/dug20uvoey7v436pjrjj43n)). But another value can be set in `THORG_SERVER_PORT` environment variable prior to starting the server.

### Script that runs thorg server
```bash
cd ${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer

# Run the run.sh script, this script will expect valid [THORG_SERVER_DEV_CONFIG_FILE] environment variable. 
${THORG_KOTLIN_MP_ROOT}/kotlin-jvm/thorgServer/run.sh
```

### Notes
- This will start up the server and block the terminal while the server is running.

### How to interact with thorg-server
See `${THORG_ROOT_DEEP_MEMORY:?}/how_to_call_thorg_server_from_cli.md`