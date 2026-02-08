## thorg-core-shared-ts

Core TypeScript library shared by `thorg-core-ts` and `thorg-presentation`.

### Layer Classification
**Green** (NodeJS-free, React-free)

### Dependencies
- **Depends on:**
  - `thorg-core-data-only-ts` - shared data structures (interfaces, types)
  - `asgard-core-shared-ts` - foundational utilities
  - `ThorgKotlinMP-thorgCoreShared` - Kotlin/JS shared code
- **Depended on by:** `thorg-core-ts`, `thorg-presentation`
- **MUST NOT depend on:**
  - NodeJS libraries (browser-safe requirement)
  - React (shared library constraint)

### Library Constraints
**NodeJS-FREE**: Used by webviews (browser context).
- Do NOT import from `ThorgKotlinMP-thorgCoreNodeJS`
- Use `ThorgKotlinMP-thorgCoreShared` for Kotlin/JS imports
