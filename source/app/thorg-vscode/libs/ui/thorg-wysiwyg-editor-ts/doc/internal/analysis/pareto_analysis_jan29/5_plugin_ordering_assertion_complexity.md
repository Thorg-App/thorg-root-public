# Pareto Violation: Plugin Ordering Assertion Infrastructure

## Component
index.ts plugin ordering assertion mechanism

## File(s)
- `/usr/local/workplace/mirror/thorg-root-mirror-3/source/app/thorg-vscode/libs/ui/thorg-wysiwyg-editor-ts/src/internal/plugins/html-elements/index.ts`

## Description
The plugin exports include an elaborate ordering assertion mechanism:
1. Module-level state flags (`remarkPluginsAccessed`, `schemaPluginsAccessed`)
2. Getter functions (`getHtmlElementsRemarkPlugins`, `getHtmlElementsSchemaPlugins`) that track access
3. An assertion function (`assertHtmlElementsPluginOrder`) for runtime verification
4. A reset function (`_resetPluginOrderTracking`) for testing

This mechanism is designed to help developers catch plugin ordering mistakes at runtime.

## Complexity Cost
- ~50 lines of assertion infrastructure code
- Module-level mutable state (anti-pattern in functional programming)
- Two ways to access the same plugins (direct exports AND getter functions)
- Consumer must remember to call `assertHtmlElementsPluginOrder()` after setup
- Reset function needed for testing (test pollution concern)

## Value Delivered
- Helps catch plugin ordering mistakes during development
- Provides console error messages explaining the required order
- Only active in DEV mode (no production overhead)

## 80/20 Analysis
The ordering requirement is already thoroughly documented in:
1. JSDoc comments on both plugin exports
2. The CLAUDE.md file with clear examples
3. The troubleshooting section of CLAUDE.md

The runtime assertion adds complexity for a problem that:
1. Would be caught immediately during manual testing (br tags would disappear)
2. Is already well-documented
3. Only happens during initial integration (not a recurring bug pattern)

**Effort/Value Ratio**: The assertion infrastructure adds ongoing maintenance burden and API surface complexity for a one-time integration mistake that is already documented and easily debuggable.

## Potential Simplification

Option 1 (Recommended): Remove assertion infrastructure entirely
- Keep only the well-documented exports
- Trust documentation + immediate visual feedback during testing
- Reduces 50 lines of code and simplifies the API

Option 2 (Moderate): Simplify to a single console.warn
- In DEV mode, have the schema plugins check if remark plugins are loaded
- No getter functions, no module state, just a simple check

Before (current):
```typescript
// Consumer must use specific getters AND call assertion
const remarkPlugins = getHtmlElementsRemarkPlugins();
const schemaPlugins = getHtmlElementsSchemaPlugins();
// ... later ...
assertHtmlElementsPluginOrder();
```

After (simplified):
```typescript
// Consumer uses exports directly, ordering documented in JSDoc
import { htmlElementsRemarkPlugins, htmlElementsSchemaPlugins } from './html-elements';
// Use them in the documented order - that's it
```

## Recommendation
**SIMPLIFY**: Remove the assertion infrastructure. The ordering requirement is a one-time concern that is already well-documented, and mistakes produce immediate, obvious symptoms (disappearing br tags). The complexity cost exceeds the value for this edge case.
