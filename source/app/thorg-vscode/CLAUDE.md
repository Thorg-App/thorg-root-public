
<file name="0_project_overview.md">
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
</file name="0_project_overview.md">

<file name="1_essential_commands.md">
## Essential Commands

### Building

```bash
# Builds thorg-server and copies JAR for thorg-vscode access.
# Necessary when making changes both on server and on client.  
./copy_thorg_server_to_vsc.sh

# 🔨 PRIOR DEEMING TASK DONE: ALWAYS run ./compile.sh 🔨
./compile.sh # Compile thorg-vscode accounts for kotlin js libraries.

# Compile specific layers
npm run compile:core
npm run compile:presentation
```

### Testing

```bash
# Sanity check (~5s if artifacts present, longer if rebuilding)
# Self-heals missing artifacts (KotlinJS libs, server JAR, DevCli JAR) then runs basic tests
./sanity_check.sh  # or on Windows: .\sanity_check.ps1

# Run all tests
npm run test

# Run VSCode-specific tests
npm run test:vscode

# Run core library tests
npm run test:core

# Run a single test file with vitest (thorg-core-shared-ts, thorg-core-ts, thorg-presentation)
./single_vitest.sh <xxx.test.ts>
```

- For each change perform sufficient testing.


### Storybook (for UI components)

```bash
# Build static Storybook
npm run build-storybook
```

### Extension Development

```bash
# Build and package extension (.vsix file)
./build.sh

# Run the extension in VSCode (ask user to test it when doing this)
./run.sh
```

### package.json command
`package.json` is partially modified by commands rather than directly see:
- [UpdatePackageCommandsCommand (modifies: package.json/contributes.commands)](thorg://notes/6qja7yh5q3xjw4ro4sclar8)
- [UpdatePackageJsonConfigurationCommand (modifies: package.json/contributes.configuration)](thorg://notes/ojjxyrvia40bsqnb5c4jfbd)

</file name="1_essential_commands.md">

<file name="2_testing_strategy.md">
## Testing Strategy

The project follows a collocated testing approach - test files are placed alongside the source files they test:

```
src/
  |- feature.ts           # Source file
  |- feature.test.ts      # Test file for feature.ts
```

Library Tests use Vitest and follow a standard structure:

```typescript
import { describe, it, expect } from 'vitest';
import { myFunction } from './myFile';

describe('My Feature', () => {
  it('should do something', () => {
    expect(myFunction()).toBe(expectedResult);
  });
});
```

AIM for GIVEN/WHEN/THEN patterns in tests.

UI components are tested with Vitest + jsdom and may use React Testing Library.

While VSCode-specific tests use `vscode-test`

## Tests with server
You can get the server client from `await IntegFactory.integServerProvider.getServerClient()`.

Heavy logic testing belongs in Kotlin integration tests, more specifically down in the thorg-core integration tests, testing the logical behaviors with harnesses such as `ThorgKernelDescribeSpec`.

TypeScript client tests should verify end-to-end integration works (sanity test calls), TS integ should NOT replicate full deep logical, but it should include sanity integration testing calling a live server and getting valid results.  

### No excuses about environment and skipping integ test
BAD:
```
 ...The 404s are expected because this is a mirror environment and the server JAR needs to be rebuilt with copy_thorg_server_to_vsc.sh...
```
GOOD:
```
> Running 'copy_thorg_server_to_vsc.sh' to ensure server jar is present and up to date. 
```

Environment is ALWAYS expected to be able to get to running integration tests. MUST NOT skip tests due to environment setup.

## In UI libraries include Playwright for E2E tests
IN `$THORG_ROOT/source/app/thorg-vscode/libs/ui` MUST use playwright for:
- Playwright with screenshot MCP to verify visual correctness of components.
- Playwright for E2E tests for UI flows.

</file name="2_testing_strategy.md">

<file name="3_code_guidance.md">
### Core Principles
You should already have the following in your context `${THORG_ROOT:?}/ai_input/memory/principles.md` make sure to follow them.


### Security
- Input validation on all external data.
- Use established security practices.
- Use established security libraries, **do NOT implement security functions yourself**.
- Proper secrets management.
    - No hardcoded secrets or credentials

## TypeScript Coding Standards

The following coding standards apply to all TypeScript code in this project. For complete details, see `.cursor/rules/typescript_common.generated.ts.mdc`.

### Be Classy
- Use classes for encapsulating state and behavior.
- Lean towards class approach over pure functions.
- Favor specific data classes like `Directory`, `FilePath`, over raw data types.

### Core Type Safety
- **Prefer `unknown` over `any`**: Use `unknown` for type-safe handling of uncertain types
- **Use strict equality (`===`, `!==`)**: Avoid abstract equality operators that perform type coercion
- **Enable `strictNullChecks`**: Design types to accurately reflect `null`/`undefined` possibilities
- **Use optional chaining (`?.`)** and **nullish coalescing (`??`)** for safe property access

### Data Structures & Types
- **Prefer string enums** or string literal union types over numeric enums
- **Use `interface` for object shapes**, `type` for unions/intersections
- **Mark properties `readonly`** for immutable data structures
- **Use discriminated unions** for variant data with exhaustive switch statements (no default case)
- **Leverage utility types** (`Partial<T>`, `Pick<T, K>`, `Omit<T, K>`, etc.) for type transformations
- **Leverage** `Branded<T>` for type-safe simple types.

### Async Programming
- **Use `async/await`** with proper error handling in `try/catch` blocks
- **Use `Promise.all()`** for concurrent operations
- **Ensure all promises are handled** - avoid "fire-and-forget" promises

### Error Handling
- **Create custom structured error classes** extending `ThorgBaseError` with structured `Val` data
- **Don't log and throw** - only log when processing errors at top level
- Never swallow exceptions silently, typically RETHROW for higher-level handling.

### Logging
- **Use structured logging** with `Out` interface and `Val` class
    - **NEVER** use `console.log`, `console.error`, etc.
      - INSTEAD: Use `OutFactory` to get an `Out` instance for logging.
        - Pass `OutFactory` to classes. Each class gets its own `Out` instance.
- **Never put values in message strings** - use `Val` with **specific** `ValType`
    - ✅ `ValType` MUST be specific to the value ✅.
    - ❌ it MUST-NOT be generic like `ValType.STRING` ❌.
- **Mark sensitive data appropriately** using `ValType` and `UserSpecificity`

### Code Organization
- **Manual dependency injection** through constructors
- **Layer separation**: VSCode layer → Presentation layer → Core library
    - Remember Light client: Push logic down to the lowest allowed layer, including pushing it behind server.
- **Named exports preferred** over default exports
- **Use barrel files (`index.ts`)** judiciously for clean import paths


### Code Style
- **Favor immutability**: Use `const`, `readonly`, spread syntax for updates
- **Self-documenting code**: Clear naming over comments, boolean prefixes (`has`, `should`, `is`)
- **Mindful `this` usage**: Use arrow functions to preserve context
- **Pure utility functions** for common data types, class methods for internal state
- **Use** `satisfies` instead of `as` for type assertions.

### Clean Changes: Avoid @Deprecated
Refactor directly rather than marking code as `@Deprecated`. When deprecation is unavoidable, execute it as a multi-step process for safety, committing as you go.

### Architecture Principles
- <HIGH_IMPORTANCE>**Single Responsibility Principle**</HIGH_IMPORTANCE>: One reason to change per class, functions do one thing.
- **Principle of Least Surprise**: Predictable behavior and clear naming
- **DRY principle**: Eliminate knowledge duplication (not just code duplication)
- **No classic singletons**: Handle single instances through top-level wiring

### Use libraries
- Use established libraries over custom implementations
    - Mistake: using system processes instead of node js libraries.
        - ❌ INCORRECT: spawn 'child_process' to call `unzip` command
        - 👍 CORRECT: use library to handle zip files.

### User Input: Asgard Quick Inputs
When prompting the user for input, use the Asgard Quick Input abstractions from `thorg-core-shared-ts`:

| Abstraction | Use Case | Import |
|-------------|----------|--------|
| `AsgardQuickInputExecutor` | Text input with optional validation | `from 'thorg-core-shared-ts'` |
| `AsgardQuickPick<TData>` | Selection from a list of choices | `from 'thorg-core-shared-ts'` |
| `AsgardQuickConfirmationFactory` | Yes/No confirmation dialogs | `from 'thorg-core-shared-ts'` |

These are VSCode-agnostic interfaces defined in `thorg-core-shared-ts/src/core/userIO/inputFromUser/`. VSCode implementations are in `thorg-vscode/src/vscode/userIO/inputFromUser/`.

- **AsgardQuickInput**: For free-form text input with validation
- **AsgardQuickPick**: For selecting from predetermined choices (generic `<TData>` for typed selection)
- **AsgardQuickConfirmation**: For simple yes/no confirmations (returns `ConfirmationResult` enum)

### Common Errors (To Avoid)
- Attempt to import from within library path instead of using library name [thorg-core-shared-ts, thorg-core-ts, thorg-presentation]:
    - ❌ INCORRECT: `import {...} from '/../thorg-core-ts/..'`
    - 👍 CORRECT: `import {...} from 'thorg-core-ts'`


</file name="3_code_guidance.md">

<file name="9_generated_pointers_to_deep_memories.md">
<deep_memory_pointers>

| File | Description |
|------|-------------|
| ${THORG_VSCODE_ROOT}/ai_input/memory/deep/in-test-code-be-liberal-with-library-usage.md | In test code, be liberal with library usage, especially for OS-specific functionality |
| ${THORG_VSCODE_ROOT}/ai_input/memory/deep/markdown-auto-save-rationale.md | Why auto-save for markdown files: Kotlin server modifies files during refactoring |
| ${THORG_VSCODE_ROOT}/ai_input/memory/deep/vscode-configuration-defaults-vs-configuration.md | Distinction between contributes.configuration and contributes.configurationDefaults in VSCode extensions |

</deep_memory_pointers>

</file name="9_generated_pointers_to_deep_memories.md">
