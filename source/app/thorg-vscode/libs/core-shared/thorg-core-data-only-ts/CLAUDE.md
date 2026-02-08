## thorg-core-data-only-ts

**DATA-ONLY library**: Contains only interfaces, types, and data classes.

### Layer Classification
**Green** (NodeJS-free, React-free)

### Dependencies
- **Depends on:** None (standalone data types)
- **Depended on by:** `thorg-core-shared-ts`, `thorg-wysiwyg-editor-ts`
- **MUST NOT depend on:**
  - NodeJS libraries (browser-safe requirement)
  - React (shared library constraint)

### Purpose
- NO logic, NO functions, NO side effects
- Pure `const` data values (e.g., theme layout defaults) are allowed alongside interfaces/types
- Allows UI libraries to depend on data structures without pulling in logic dependencies
- Sits below `thorg-core-shared-ts` in the dependency hierarchy
