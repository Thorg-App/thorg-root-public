# SSE Client Cleanup - Private Implementation Notes

## Task Understanding

Two refactoring tasks for SSE client code:
1. **sseEventWiring.ts**: Replace nullable `out` with required `OutFactory` parameter
2. **ThorgSSEClientImpl.ts**: Make `connectToMainWebviewStream` more generic by accepting SSE path

## Plan

**Goal**: Clean up SSE client code to require OutFactory and support configurable SSE paths

**Steps**:
1. [x] Read and understand existing code
2. [x] Update `SseConnectionOptions` interface - remove `out?: Out`
3. [x] Update `createSseConnection` in sseEventWiring.ts to use OutFactory
4. [x] Update `ThorgSSEClientImpl` to pass OutFactory and accept path parameter
5. [x] Update `ThorgSSEClient` interface for generic path support
6. [x] Integration test already passes - uses `IntegFactory.outFactory` directly
7. [x] Run compile to verify
8. [x] Run tests

**Files modified**:
- `thorg-core-shared-ts/src/core/thorgClient/ThorgSSEClient.ts` - interface changes
- `thorg-core-shared-ts/src/core/thorgClient/sse/sseEventWiring.ts` - require OutFactory
- `thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts` - generic path, pass OutFactory
- `thorg-core-shared-ts/src/core/thorgClient/impl/index.ts` - export new types

## Design Decisions

### 1. OutFactory in createSseConnection
- Added `outFactory: OutFactory` as a direct parameter (not in options)
- Creates Out with class name `[sseEventWiring]` using bracket notation to indicate it's a function, not a class
- This ensures logging is always available with proper context

### 2. Generic Path Support
- Added `connectToStream(streamPath, handlers, options)` method to interface
- `connectToMainWebviewStream` calls `connectToStream` internally
- Exported `SSE_STREAM_PATHS` and `SseStreamPath` type for callers who want type-safe path access

### 3. Removed `out?: Out` from SseConnectionOptions
- Since OutFactory is now required at the function level, there's no need for optional `out` in options
- This follows the principle of requiring logging infrastructure rather than making it optional

## Current Status
- COMPLETED
- All tests pass (853 core tests, 295 vscode tests, 7 integration tests)
- Compilation successful
