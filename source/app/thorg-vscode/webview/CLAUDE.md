## thorg-vscode/webview

Webview layer that hosts React components from `thorg-presentation`.

### Layer Classification
**Purple** (React-dependent, NodeJS-free)

### Dependencies
- **Depends on:**
  - `thorg-vscode-shared-ts` - messaging with extension
  - `thorg-presentation` - React presentation components
- **Managed by (indirectly):** `thorg-vscode/src` (via messaging, no direct import from src to webview)
- **MUST NOT depend on:** NodeJS libraries (runs in browser context)

### Communication Pattern
- No direct import between `thorg-vscode/src` and `webview`
- Communication is done through the messaging system in `thorg-vscode-shared-ts`
