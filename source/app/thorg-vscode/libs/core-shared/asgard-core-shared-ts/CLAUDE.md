## asgard-core-shared-ts

Foundational browser-safe TypeScript library. The lowest-level TS library in the dependency hierarchy.

### Layer Classification
**Green** (NodeJS-free, React-free)

### Dependencies
- **Depends on:** Nothing (base layer)
- **MUST NOT depend on:**
  - Any `thorg` packages
  - NodeJS libraries (browser-safe requirement)
  - React (shared library constraint)

### Purpose
Contains core utilities that both `asgard` and `thorg` layers can depend on.
