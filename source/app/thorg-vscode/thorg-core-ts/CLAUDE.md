## thorg-core-ts

Core TypeScript library with business logic. NodeJS-dependent.

### Layer Classification
**Orange** (NodeJS-dependent, React-free)

### Dependencies
- **Depends on:**
  - `thorg-core-shared-ts` - shared core utilities
  - `ThorgKotlinMP-thorgCoreNodeJS` - Kotlin/JS NodeJS code
  - NodeJS Libraries
- **Depended on by:** `thorg-vscode/src`

### Library Constraints
**NodeJS-OK**: Runs in VSCode extension host (Node.js context).
- Can import from `ThorgKotlinMP-thorgCoreNodeJS` for Kotlin/JS

### Testing
- vitest with [integration tests & unit tests].