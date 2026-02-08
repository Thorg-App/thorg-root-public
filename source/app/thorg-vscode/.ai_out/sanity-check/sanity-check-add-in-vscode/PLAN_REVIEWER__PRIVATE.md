# PLAN_REVIEWER Private State

## Review Context

Reviewed plan for sanity check implementation in thorg-vscode. The task is to create a fast sanity check that validates the development environment.

## Key Findings from Code Analysis

### Existing Infrastructure Reviewed

1. **build.gradle.kts** - Already has `validateServerJarIsPresent` task. Good pattern to follow.

2. **ThorgServerClient.shallowcheck.integtest.ts** - The actual sanity test. Key observation:
   - Uses `IntegFactory.integServerProvider.getServerClient()`
   - Does NOT use DevCli JAR
   - Tests basic search, ping, time filters, graph visualization
   - Server startup timeout: 30 seconds
   - Individual test timeout: 10 seconds

3. **DevCliCacher.ts** - Caches DevCli JAR from build location to `.dev_out/`. Used by OTHER integration tests, not shallow check.

4. **TestPathFinder.ts** - Shows path resolution logic. Confirms:
   - DevCli original: `thorg-root/source/libraries/kotlin-mp/kotlin-jvm/thorgDevCli/build/libs/thorgDevCli-1.0.0-uberJar.jar`
   - DevCli cached: `.dev_out/thorgDevCli-uberJar.jar`
   - Server JAR: `server/thorgServer.jar`

5. **vitest.integtest.config.mts** - Shows test configuration for integration tests.

6. **package.json** - Shows existing npm scripts structure.

## Critical Analysis

The plan's inclusion of DevCli JAR validation is unnecessary for the shallow check tests. This is the main simplification opportunity.

Trace of shallow check test dependencies:
```
ThorgServerClient.shallowcheck.integtest.ts
  -> IntegFactory.integServerProvider.getServerClient()
    -> Starts thorg server using thorgServer.jar
    -> Does NOT use DevCli
```

The DevCliCacher is used by tests that need to set up test workspaces (via DevCli commands), but the shallow check tests just ping the server and run searches.

## Recommendations Priority

1. HIGH: Remove DevCli from sanity check (10-30s savings)
2. MEDIUM: Use --include pattern instead of --testNamePattern
3. LOW: PowerShell/bash wrapper consistency

## Decision: Approve with Revisions

The plan is solid but can be simplified. The revisions are recommendations, not blockers. The implementer can proceed and decide whether to incorporate the simplifications.
