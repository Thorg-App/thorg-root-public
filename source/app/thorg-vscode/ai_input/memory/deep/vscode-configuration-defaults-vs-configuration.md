---
desc: "Distinction between contributes.configuration and contributes.configurationDefaults in VSCode extensions"
---

## contributes.configuration vs contributes.configurationDefaults

These are TWO DIFFERENT contribution points in VSCode extensions:

### contributes.configuration (Thorg Custom Settings)
- Defines NEW settings specific to the extension (e.g., `thorg.startupSetup.machineName`)
- In Thorg: GENERATED from TypeScript via `PackageJsonConfigurationUpdater`
- Do NOT edit directly - modify TypeScript definitions instead

### contributes.configurationDefaults (VSCode Setting Defaults)
- Sets DEFAULT values for EXISTING VSCode settings
- Used to provide sensible defaults for the extension's use case
- In Thorg: STATIC declaration, edit directly in `package.json`
- Users can always override in their settings

### Example: Auto-save for Markdown
```json
"configurationDefaults": {
  "[markdown]": {
    "files.autoSave": "onFocusChange"
  }
}
```

This sets defaults for markdown files only. Users retain full control to override.

See [Updated and Flickering](thorg://notes/vant4lpp0gpk1yob8yblaz2) for rationale on `onFocusChange` vs `afterDelay`.
