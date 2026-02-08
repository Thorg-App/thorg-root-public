## Project Overview

Thorg VSCode is a VSCode extension for Personal Knowledge Management using the Thorg Server. The codebase follows a layered architecture with multiple libraries.
### Library Dependency Principles

- **thorg depends on asgard**: Never the other way around (`asgard` MUST NOT depend on `thorg`)
- **"shared" = No NodeJS, No React**: Libraries with "shared" in the name are browser-safe and don't depend on NodeJS or React.
- Libraries that depend on React should **NOT** depend on NodeJS. 

### Layer Categories

| Color  | Meaning                           | Libraries                                                  |
|--------|-----------------------------------|------------------------------------------------------------|
| Green  | NodeJS-free, React-free           | `asgard-core-shared-ts`, `thorg-core-shared-ts`, `thorg-core-data-only-ts`, `thorg-vscode-shared-ts` |
| Orange | NodeJS-dependent, React-free      | `thorg-vscode/src`, `thorg-core-ts`                        |
| Purple | React-dependent, NodeJS-free      | `thorg-vscode/webview`, `thorg-presentation`, `thorg-wysiwyg-editor-ts`, `thorg-react-primitives`, `thorg-react-flow`, `thorg-ui-test-tools` |

### Library Locations

Detailed documentation for each library is in their respective `CLAUDE.md` files:
- `libs/core-shared/` - Core shared libraries (NodeJS-free, React-free)
- `libs/ui/` - UI component libraries (React-dependent)
- `thorg-core-ts/` - Core NodeJS library
- `thorg-presentation/` - Presentation layer
- `thorg-vscode-shared-ts/` - VSCode/Webview shared messaging
- `src/` - VSCode extension entry point
- `webview/` - Webview entry point

For visualization see [VSC Library Layering Diagram](thorg://notes/a89acgeu1cok3b5mnyhgeuf)

## Thorg Server: core logic
- Thorg server contains the core logic written in Kotlin.
- Each new VSCode release will have its OWN packaged thorg-server. Hence, no need for backward compatibility.