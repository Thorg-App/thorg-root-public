# Expose awaitSettled API in TypeScript Client

## Summary

Exposed the Thorg server's `awaitSettled` API endpoint from the TypeScript client, allowing client code to wait for the kernel to finish processing all outstanding events.

## What Was Done

1. **Created Data Types**
   - `AwaitSettledApiRequest` - Request interface with `timeoutMillis: number`
   - `AwaitSettledApiResponse` - Response interface with `settled: boolean`

2. **Added Interface Method**
   - Added `awaitSettled(request: AwaitSettledApiRequest): Promise<AwaitSettledApiResponse>` to `ThorgServerClient` interface

3. **Implemented Method**
   - Implemented `awaitSettled` in `ThorgServerClientL1Impl` class
   - Calls POST to `/sync/await-settled` endpoint

4. **Updated Mock**
   - Added `awaitSettled` to the mock client in `ThorgClientProviderImpl.test.ts`

5. **Created Integration Test**
   - Added `ThorgServerClient.awaitSettled.integtest.ts` with tests for:
     - Valid response with reasonable timeout
     - Zero timeout handling
     - Consistent responses on multiple calls

## Files Modified

| File | Change |
|------|--------|
| `thorg-core-shared-ts/src/core/thorgClient/data/AwaitSettledApiRequest.ts` | NEW - Request type |
| `thorg-core-shared-ts/src/core/thorgClient/data/AwaitSettledApiResponse.ts` | NEW - Response type |
| `thorg-core-shared-ts/src/core/thorgClient/data/index.ts` | Added exports |
| `thorg-core-shared-ts/src/core/thorgClient/ThorgServerClient.ts` | Added `awaitSettled` method |
| `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgServerClientImpl.ts` | Implemented `awaitSettled` |
| `thorg-core-shared-ts/src/core/thorgClient/ThorgClientProvider/impl/ThorgClientProviderImpl.test.ts` | Updated mock |
| `thorg-core-ts/src/core/thorgClient/ThorgServerClient.awaitSettled.integtest.ts` | NEW - Integration tests |

## Testing

- Compilation: PASSED
- All tests: PASSED (86 test files)

## Usage Example

```typescript
const client: ThorgServerClient = await thorgClientProvider.getClient();

// Wait up to 5 seconds for the kernel to settle
const response = await client.awaitSettled({ timeoutMillis: 5000 });

if (response.settled) {
  console.log('Kernel has settled - all events processed');
} else {
  console.log('Kernel did not settle within timeout');
}
```
