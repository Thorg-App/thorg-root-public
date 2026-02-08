# PLANNER PUBLIC - Sanity Check Implementation

## Overview

This document summarizes the planning for a sanity check mechanism in thorg-vscode.

## Problem Statement

Developers need a fast way to verify their development environment is properly configured before running full test suites. Missing Kotlin artifacts or broken server configurations cause slow, confusing failures deep in test execution.

## Solution Summary

Create a `./sanity_check.sh` (and `./sanity_check.ps1` for Windows) that invokes a Gradle `sanityCheck` task. The task validates:

1. Server JAR present (`server/thorgServer.jar`)
2. Kotlin JS libs present (`kotlin-libs/thorgCoreShared/`, `kotlin-libs/thorgCoreNodeJS/`)
3. DevCli JAR available for tests (`.dev_out/thorgDevCli-uberJar.jar`)
4. Basic search functionality works (runs existing shallow check tests)

## Architecture Decision

**Gradle-first with thin shell wrappers**

- All logic lives in `build.gradle.kts`
- `sanity_check.sh` calls `./gradlew sanityCheck`
- `sanity_check.ps1` calls `node gradle.js sanityCheck`

This ensures:
- Single source of truth (Gradle)
- Cross-platform consistency
- Easy to extend with new validations

## Key Outputs

### Files to Create
- `sanity_check.sh` - Bash wrapper
- `sanity_check.ps1` - PowerShell wrapper

### Files to Modify
- `build.gradle.kts` - New Gradle tasks
- `package.json` - New npm scripts

### New Gradle Tasks
- `validateKotlinJsLibsPresent` - Checks for Kotlin JS libs
- `ensureDevCliJarPresent` - Builds DevCli JAR if missing
- `runShallowCheckTests` - Runs shallow check integration tests
- `sanityCheck` - Aggregate task running all of the above

### New npm Scripts
- `integtest:sanity` - Runs shallow check tests via vitest pattern
- `sanity` - Alias for `node gradle.js sanityCheck`

## Usage

After implementation:

```bash
# Linux/Mac
./sanity_check.sh

# Windows
.\sanity_check.ps1

# Or via npm
npm run sanity

# Or directly via Gradle
./gradlew sanityCheck
```

## Expected Runtime

- Artifact validation: ~1 second
- DevCli build (if needed): ~10-30 seconds
- Shallow check tests: ~10 seconds
- **Total: 15-45 seconds** depending on cache state

## Implementation Plan Location

Full implementation details in: `PLAN.md` (same directory)
