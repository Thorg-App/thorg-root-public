# Phase 7 Planning - Private Context

## Session Date
2026-01-20

## Revision History
- Initial plan: Created
- Revision 1: Addressed reviewer feedback (this session)

## Files Analyzed

### SSE Implementation (Phases 1-6)
- `ThorgMainWebviewSseController.kt` - Controller at `/sse/per-view/thorg-main-webview`
- `ThorgExtHostSseController.kt` - Controller at `/sse/per-view/thorg-ext-host`
- `SseFluxBuilder.kt` - Builds Flux with heartbeats, error handling
- `SseEventBroadcaster.kt` - Interface + Impl for broadcasting events

### Test Infrastructure
- `MicronautAsgardDescribeSpec.kt` - Kotest base class with Micronaut context
- `ThorgMainWebviewSseControllerIntegTest.kt` - Existing bean wiring tests (Kotest)
- `PingControllerIntegTest.kt` - Example @MicronautTest + JUnit5 pattern (NO test guard!)
- `ControllerVisitHistoryIntegTest.kt` - Another @MicronautTest example (NO test guard!)
- `integTest.kt` - Contains `isIntegTestEnabled()` function

### Related Docs
- `07-testing-production.md` - Phase 7 requirements
- `d09-testing-framework.md` - Decision: use @MicronautTest + JUnit5

## Key Findings

### Current Test Coverage
- Bean wiring: COMPLETE
- Event propagation through bridge: COMPLETE
- HTTP-level SSE stream: MISSING

### Production Checklist Status
| Item | Done? |
|------|-------|
| Reactor Flux | YES |
| TEXT_EVENT_STREAM annotation | YES |
| Flux<Event<T>> return | YES |
| @Serdeable DTOs | YES (via @OmniExport) |
| Request ID capture | YES |
| Out/ValType logging | YES |
| In-band error events | YES |
| 15s heartbeat | YES |
| Sinks.directBestEffort() | YES |
| Max 3 connections | NO (not in scope) |
| Integration tests | MISSING |

### Design Decisions Made
1. Use separate test class for HTTP-level tests (SseHttpIntegTest.kt)
2. Use @MicronautTest + JUnit5 (per d09 decision)
3. Test only ThorgMainWebview endpoint (identical code path)
4. Skip pre-stream error test (no inputs to validate)
5. Verify in-stream error handling via code review (KISS)

### Test Naming
Per thorgServer CLAUDE.md: @MicronautTest classes MUST use camelCase

### JUnit5 Integration Test Guard
**IMPORTANT DISCOVERY**: Existing @MicronautTest tests do NOT use `isIntegTestEnabled()` guard!
- `PingControllerIntegTest` - no guard
- `ControllerVisitHistoryIntegTest` - no guard
- This is a pre-existing inconsistency with CLAUDE.md requirements
- New SSE test class will use `Assumptions.assumeTrue(isIntegTestEnabled())` in @BeforeEach

## Reviewer Feedback Addressed

### ACCEPTED
1. Integration test guard (Assumptions.assumeTrue approach)
2. Heartbeat test -> unit test for config only
3. Combine content-type + event structure tests
4. Skip in-stream error test (code review only)
5. More detail on SSE stream handling

### REJECTED
1. Re-evaluate need for HTTP-level testing (kept 1 smoke test)
2. Fix PingControllerIntegTest first (out of scope)

## Next Steps for Implementer
1. Create `SseHttpIntegTest.kt` with @MicronautTest
2. Add `@BeforeEach` with `Assumptions.assumeTrue(isIntegTestEnabled())`
3. Implement combined content-type + event structure test
4. Create unit test for heartbeat interval constant
5. Update production checklist and move to done/
