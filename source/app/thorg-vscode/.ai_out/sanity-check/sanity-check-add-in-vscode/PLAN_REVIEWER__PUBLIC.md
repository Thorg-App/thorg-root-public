# PLAN_REVIEWER PUBLIC - Sanity Check Plan Review

## Review Status: APPROVED WITH MINOR REVISIONS

The plan can proceed to implementation. PLAN_ITERATION can be skipped.

## Summary

The plan is well-structured and follows good architectural principles (Gradle-first, leveraging existing infrastructure). The main feedback is an opportunity for simplification: the DevCli JAR validation is not needed for shallow check tests and adds 10-30 seconds to what should be a fast sanity check.

## Key Recommendations

### Strongly Recommended: Remove DevCli from Sanity Check

After analyzing `ThorgServerClient.shallowcheck.integtest.ts`, the shallow check tests only need:
- Server JAR (already validated by existing task)
- Kotlin JS libs (new validation task)

They do NOT use DevCli. Removing DevCli validation reduces sanity check time from 15-45s to 10-15s.

### Recommended: Use Robust Test Pattern

Instead of:
```
vitest run ... --testNamePattern='shallowcheck'
```

Use:
```
vitest run ... --include '**/ThorgServerClient.shallowcheck.integtest.ts'
```

This fails explicitly if the test file is renamed/deleted rather than silently passing with 0 tests.

## Updated Task Hierarchy (Simplified)

```
sanityCheck
+-- validateServerJarIsPresent (existing)
+-- validateKotlinJsLibsPresent (new)
+-- runShallowCheckTests (new)
```

No DevCli validation needed.

## Files Changed

Full review details in: `PLAN_REVIEW.md`

## Next Step

The IMPLEMENTER can proceed with implementation, incorporating the simplification recommendations as appropriate.
