# Thorg Core TypeScript Library

[thorg-core-ts](thorg://notes/d9etxd0vu3b751semvn8spw)

Core TypeScript library for the Thorg project.

## Development

### Testing

Tests are collocated with the source files and use Vitest as the testing framework. Test files should be named with the `.test.ts` suffix.

To run tests:

```
npm run test:core            # Run all tests
npm run test:core:watch      # Run tests in watch mode
npm run test:core:coverage   # Run tests with coverage report
```

Example test file structure:

```
src/
  |- feature.ts           # Source file
  |- feature.test.ts      # Test file for feature.ts
```

When writing tests, use the standard Vitest test structure:

```typescript
import { describe, it, expect } from 'vitest';
import { myFunction } from './myFile';

describe('My Feature', () => {
  it('should do something', () => {
    expect(myFunction()).toBe(expectedResult);
  });
});
``` 
