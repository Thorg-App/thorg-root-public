Demo sets up a local workspace that contains a thorg vault, and runs the server against the thorg vault.

To invoke the demo run:

```bash
./run_server_against_submodule_test_data.sh
```
(Demo does not require set up of any environment variables.)

After running demo you can test getting the notes using:

```bash
$THORG_SERVER/shell/api/notes_get_all.sh | jq
```

