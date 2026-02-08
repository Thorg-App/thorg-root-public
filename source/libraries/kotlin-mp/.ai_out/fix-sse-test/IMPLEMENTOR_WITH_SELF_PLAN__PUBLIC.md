# Fix SSE HTTP Integration Test

## Summary

Fixed the failing `SseHttpIntegTest.sseEndpointReturnsCorrectContentType()` test by adding the required `Accept: text/event-stream` header to the HTTP request.

## Problem

The test was failing with:
```
java.lang.AssertionError: "application/json" should include substring "text/event-stream"
```

## Root Cause

The raw Java `HttpClient` in the test was not setting the `Accept: text/event-stream` header. Micronaut performs content negotiation and was falling back to JSON when no proper Accept header was present.

## Fix Applied

Added the `Accept` header to the HTTP request in `SseHttpIntegTest.kt`:

```kotlin
val request = HttpRequest.newBuilder()
    .uri(URI.create("http://localhost:${embeddedServer.port}${ThorgServerConstants.Sse.PerView.THORG_MAIN_WEBVIEW}"))
    .header("Accept", "text/event-stream")  // Added this line
    .GET()
    .build()
```

## Files Modified

- `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/SseHttpIntegTest.kt`
  - Added `.header("Accept", "text/event-stream")` to the HTTP request builder (line 55)

## Verification

Test passes after a clean build:
```bash
export ASGARD_RUN_INTEG_TESTS=true && ./gradlew :kotlin-jvm:thorgServer:clean :kotlin-jvm:thorgServer:singleJvmTest -PtestClass="com.thorg.server.controller.sse.SseHttpIntegTest"
```

Result: `BUILD SUCCESSFUL`

## Notes

- The initial test run after the fix still failed due to stale KSP-generated serialization artifacts
- A clean build was required to regenerate the Micronaut Serde introspections for the SSE event classes
- The `@SerdeImport` annotations on `SseFluxBuilder` are correctly generating the necessary serialization code
