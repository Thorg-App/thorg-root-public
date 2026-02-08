## thorg-vscode/src

Top level VSCode extension layer that integrates with VSCode API.

### Layer Classification
**Orange** (NodeJS-dependent, React-free)

### Dependencies
- **Depends on:**
  - `thorg-core-ts` - core business logic
  - `thorg-vscode-shared-ts` - messaging with webviews
- **Manages (indirectly):** `thorg-vscode/webview` (via messaging, no direct import)

### Testing
- Uses `vscode-test`.

### New commands notes
- Do NOT manually change commands in package.json. (We use `UpdatePackageCommandsCommand` for that)
- `CommandTitleGenerator` must be updated when adding new commands.

### Logging
- **NEVER** use `outputChannel.appendLine()` directly for logging
- Always use `Out` interface (`out.infoNoWaiting()`, `out.debugNoWaiting()`, etc.)
- For early activation (before `PreInitOutFactory`): use `outChannelOnly` from `OutGeneral`