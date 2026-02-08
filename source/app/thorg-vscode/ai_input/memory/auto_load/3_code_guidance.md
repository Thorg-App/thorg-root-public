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

