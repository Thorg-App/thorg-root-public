## TypeScript Coding Standards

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
- **Use `satisfies`** instead of `as` for type assertions

### Async Programming
- **Use `async/await`** with proper error handling in `try/catch` blocks
- **Use `Promise.all()`** for concurrent operations
- **Ensure all promises are handled** - avoid "fire-and-forget" promises

### Error Handling
- **Create custom structured error classes** with meaningful context
- **Don't log and throw** - only log when processing errors at top level
- Never swallow exceptions silently - rethrow for higher-level handling

### Code Organization
- **Manual dependency injection** through props/constructors
- **Named exports preferred** over default exports
- **Use barrel files (`index.ts`)** judiciously for clean import paths

### Constants
- **Extract constants** to `src/internal/constants/`
  - Configuration should stay in config.

### Code Style
- **Favor immutability**: Use `const`, `readonly`, spread syntax for updates
- **Self-documenting code**: Clear naming over comments, boolean prefixes (`has`, `should`, `is`)
- **Mindful `this` usage**: Use arrow functions to preserve context
- **Pure utility functions** for common data types, class methods for internal state

### Documentation and Comments
- **Code explains WHAT & HOW**
- **Comments explain WHY** (and complex HOW when needed)
- **TSDoc/JSDoc**: Must be **succinct** (briefly and clearly expressed), not verbose
- **Interfaces**: Document contracts and expectations (WHAT)

### Common Errors to Avoid
1. **Using `any` type**: Use `unknown` and narrow appropriately
2. **Fire-and-forget promises**: Always handle promise rejections
3. **Mutable state in React**: Use state setters, don't mutate directly
4. **Missing cleanup**: Always return cleanup functions from `useEffect`
5. **Over-memoization**: Don't prematurely optimize with `useMemo`/`useCallback`
6. **Testing implementation details**: Test behavior and outcomes, not internal state