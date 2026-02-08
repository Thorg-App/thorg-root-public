# Architecture Adherence Review: Webview Logging Feature

**Branch:** out-logging-from-webview
**Reviewer:** Architecture Adherence Reviewer
**Date:** 2026-01-22

---

## Summary

The webview logging feature routes logs from the webview layer to the extension's output channel and rotating log files. The implementation follows a clean message-passing architecture that respects layer boundaries.

---

## Strengths

1. **Clean Layer Separation:** The webview-to-extension communication uses the established message-passing pattern through `thorg-vscode-shared-ts`, avoiding direct coupling between webview and VSCode extension.

2. **Proper Dependency Flow:**
   - `WebviewLogSink` is placed in `thorg-vscode-shared-ts` (correct - shared messaging layer)
   - `WebviewLogReceiver` is placed in `thorg-vscode/src` (correct - VSCode extension layer)
   - Uses `thorg-core-shared-ts` types (`LogEntry`, `LogSink`, `OutFactory`) which are properly shared across all layers

3. **SRP Compliance:**
   - `WebviewLogSink`: Single responsibility - send log entries via webview API
   - `WebviewLogReceiver`: Single responsibility - receive and forward log messages to sink
   - Clear separation between sending (webview side) and receiving (extension side)

4. **Defensive Design:**
   - `NoThrowLogSinkDecorator` wraps sinks to prevent logging failures from propagating
   - `WebviewLogSink` catches errors and falls back to `console.error`

5. **Resource Management:** Proper `Disposable` implementation with `dispose()` calling `unsubscribe()`.

---

## Concerns

### IMPORTANT

#### 1. `thorg-presentation` receiving `OutFactory` - Potential Architecture Blur

**Location:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx` (lines 36-48)

**Issue:** The `ThorgViewVSCProps` interface now includes `outFactory: OutFactory`. While `OutFactory` is from `thorg-core-shared-ts` (allowed dependency), this creates a pattern where presentation components become responsible for logging orchestration.

**Impact:**
- Presentation layer components typically should receive pre-configured dependencies rather than factories
- Creates a pattern where each presentation component must know about logging infrastructure

**Recommendation:** Consider two options:
1. **Accept as-is:** The `outFactory` is from `thorg-core-shared-ts` which is an allowed dependency. This is a reasonable approach for allowing presentation components to log.
2. **Alternative:** Pass a pre-created `Out` instance instead of `OutFactory` to components. This would make components simpler (they just use `Out`) rather than creating their own `Out` instances.

**Verdict:** This is an architectural style choice, not a violation. The current approach works and follows dependency rules. Marking as IMPORTANT for awareness, not blocking.

### MINOR

#### 2. Example Logging Added to Component

**Location:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/thorg-presentation/src/components/vsc/view/ThorgViewVSC/ThorgViewVSC.tsx` (lines 45-48)

**Issue:** The "ThorgViewVSC mounted" log message appears to be example code demonstrating the feature rather than production-necessary logging.

**Impact:** Low. This is cosmetic noise but harmless.

**Recommendation:** Consider removing or commenting out if this was just for demonstration. If intentional for debugging, it should stay.

#### 3. Type Narrowing in Initializer.ts

**Location:** `/usr/local/workplace/mirror/thorg-root-mirror-4/source/app/thorg-vscode/src/vscode/startup/Initializer.ts` (line 173)

**Issue:** Changed `outFactory: OutFactory` to `outFactory: MainOutFactory` in constructor. This creates tighter coupling to the concrete implementation rather than the interface.

**Impact:** Low. `MainOutFactory` is always the implementation used in the extension context, and the `getLogSink()` method is needed.

**Recommendation:** If `getLogSink()` becomes part of a standard pattern, consider extracting an interface like `OutFactoryWithSink` that extends `OutFactory`. For now, acceptable as-is since this is top-level wiring.

---

## Simplification Opportunities

None identified. The implementation is appropriately simple for the problem it solves.

---

## Decision Points for Human Review

1. **OutFactory vs Out in Presentation Layer:** The current implementation passes `OutFactory` to presentation components, which then create their own `Out` instances. Alternative: pass `Out` directly. This is a style preference.

2. **Example Log Message:** The "ThorgViewVSC mounted" log appears to be for demonstration. Decide whether to keep it for debugging value or remove it.

---

## Overall Assessment

### APPROVED

The architecture is sound:
- Layer boundaries respected (webview -> shared -> extension)
- Dependency directions correct (`thorg-presentation` -> `thorg-core-shared-ts`)
- Message-passing pattern properly used for cross-context communication
- Clean separation of concerns between sender (`WebviewLogSink`) and receiver (`WebviewLogReceiver`)
- Proper resource management with `Disposable` pattern

No blocking issues. Minor concerns are documented for awareness but do not require changes before merge.
