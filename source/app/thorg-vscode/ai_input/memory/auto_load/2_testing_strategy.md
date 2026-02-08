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
