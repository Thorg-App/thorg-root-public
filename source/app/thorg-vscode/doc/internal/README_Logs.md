### Viewing Logs

The extension provides several scripts for viewing logs:


```bash

# View all logs
"${THORG_VSCODE_SCRIPT_DIR:?}"/log/log_cat.sh

# Follow logs in real-time
"${THORG_VSCODE_SCRIPT_DIR:?}"/log/log_tail.sh

# Follow only error logs
"${THORG_VSCODE_SCRIPT_DIR:?}"/log/log_tail_ERRORs.sh
```
