# IMPLEMENTOR_WITH_SELF_PLAN__PRIVATE.md

## Task Understanding
Refactor the SSE API path from `/sse/per-view` to `/vsc/sse/per-view`.

This is a straightforward string replacement across multiple files:
- Source code (Kotlin + TypeScript)
- Tests
- Documentation

## Plan

**Goal**: Change SSE API path prefix from `/sse/per-view` to `/vsc/sse/per-view`

**Steps**:
1. [x] Read and understand all affected files
2. [x] Update ThorgServerConstants.kt - change PATH_PREFIX
3. [x] Update ThorgSSEClientImpl.ts - change MAIN_WEBVIEW path
4. [x] Update ThorgMainWebviewSseControllerIntegTest.kt - update test assertions
5. [x] Update documentation files (5 files)
6. [x] Run tests to verify changes work

**Files touched**:
- `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/serverInterface/ThorgServerConstants.kt`
- `source/app/thorg-vscode/thorg-core-shared-ts/src/core/thorgClient/impl/ThorgSSEClientImpl.ts`
- `source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/test/kotlin/com/thorg/server/controller/sse/ThorgMainWebviewSseControllerIntegTest.kt`
- `source/libraries/kotlin-mp/doc/plan/sse/tasks/done/06-typescript-client.md`
- `source/libraries/kotlin-mp/doc/plan/sse/tasks/done/04-event-broadcasting.md`
- `source/libraries/kotlin-mp/doc/plan/sse/tasks/done/03-server-controllers.md`
- `source/libraries/kotlin-mp/doc/plan/sse/sse-high-level-plan.md`
- `source/libraries/kotlin-mp/doc/plan/sse/decisions_why/d03-one-endpoint-per-view.md`

**Testing**: Run the integration test for SSE controller

## Progress

### Step 1: Read files - DONE
All files read and understood.

### Step 2: Update ThorgServerConstants.kt - DONE
Changed `PATH_PREFIX = "/sse/per-view"` to `PATH_PREFIX = "/vsc/sse/per-view"`

### Step 3: Update ThorgSSEClientImpl.ts - DONE
Changed `MAIN_WEBVIEW: '/sse/per-view/thorg-main-webview'` to `MAIN_WEBVIEW: '/vsc/sse/per-view/thorg-main-webview'`

### Step 4: Update ThorgMainWebviewSseControllerIntegTest.kt - DONE
Updated test descriptions and assertions to use new paths.

### Step 5: Update documentation - DONE
All 5 documentation files updated with new path pattern.

### Step 6: Run tests - DONE
Integration test passed: BUILD SUCCESSFUL

## Status: COMPLETED
