# PID in Logging Implementation Plan

## Overview
Add Process ID (PID) to server log output to identify intertwined logs from multiple server instances.

## Design Decision
Follow the existing `threadInfoProvider` pattern - create an eager singleton `pidGetter()` function using expect/actual.

## Changes Required

### 1. Create pidGetter singleton (expect/actual)
**Files:**
- `asgardCore/src/commonMain/kotlin/com/asgard/core/platform/pidGetter.kt` - expect function
- `asgardCore/src/jvmMain/kotlin/com/asgard/core/platform/pidGetter.jvm.kt` - actual with eager singleton
- `asgardCore/src/iosMain/kotlin/com/asgard/core/platform/pidGetter.iosArm64.kt` - actual with TODO

### 2. Add `pid` field to OutDataLine
**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/OutDataLine.kt`
- Add `val pid: Long` field

### 3. Add `pid` field to LogLine
**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/out/data/LogLine.kt`
- Add `val pid: Long` field
- Update `fromOutDataLine()` to map the field

### 4. Update OutDataLineBuilder
**File:** `asgardCore/src/commonMain/kotlin/com/asgard/core/out/impl/OutDataLineBuilder.kt`
- Import pidGetter
- Capture PID when building OutDataLine

### 5. Remove PIDGetterFactory
**File:** `kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/setup/startup/factory/micronaut/ServerThorgAppFactory.kt`
- Delete `PIDGetterFactory` class (no longer needed - using eager singleton)

## Implementation Order
1 → 2 → 3 → 4 → 5 → Test
