# Migration Plan Summary: Test Management npm -> Gradle (v2)

## Revision Summary

Plan v2 incorporates all reviewer feedback. The plan is significantly simplified and a bug in Docker test handling was identified and fixed.

---

## Reviewer Feedback Response

### ACCEPTED: Docker Skip Removal (BLOCKING)

**Feedback**: The shell script `run_vscode_visual_tests_if_not_docker.sh` unnecessarily skips `test:vscode:unit` and `test:vscode:integ` in Docker environments.

**Investigation Result**: Confirmed. Both configs use `environment: 'node'`:
- `src/vitest.unittest.config.mts` line 8: `environment: 'node'`
- `src/vitest.integtest.config.mts` line 8: `environment: 'node'`

These are standard Node.js tests, NOT GUI tests. They run fine in Docker.

**Resolution**:
- Shell script will be deleted
- vitest tests run unconditionally
- Only `vscode-test` (requires X11) uses Docker detection

### ACCEPTED: Task Simplification (MAJOR - PARETO)

**Feedback**: ~30 tasks is over-engineering when ~10 would deliver 80% value.

**Resolution**:
- Reduced from ~30 individual tasks to ~10 aggregate tasks
- Watch/coverage modes remain as direct npm scripts (already work)
- Individual unit/integ separation removed - module tasks run both

### ACCEPTED: Windows Testing (MINOR)

**Feedback**: Add Windows verification to each phase.

**Resolution**: Each phase now includes explicit Windows verification steps.

### NO REJECTIONS

All reviewer feedback was valid and accepted.

---

## Updated Plan Summary

### New Task List (~10 tasks instead of ~30)
```
// Module-level (7 tasks)
testAsgardCoreShared, testCoreDataOnly, testCore, testCoreShared,
testVscodeShared, testPresentation, testVscodeVitest

// Aggregate (5 tasks)
testWithoutVscWithoutLoad, testVscode, testWithoutLoad, test, testAll
```

### Updated Phases

| Phase | Focus | Effort |
|-------|-------|--------|
| 1 | Module-level test tasks | 30 min |
| 2 | Cross-module aggregate tasks | 20 min |
| 3 | Update package.json | 20 min |
| 4 | Remove obsolete shell script | 10 min |

**Total: ~1.5 hours** (reduced from ~3 hours)

### Key Changes from v1

| Aspect | v1 | v2 |
|--------|----|----|
| Task count | ~30 | ~10 |
| Docker skip for vitest | Yes (incorrect) | No (fixed) |
| Watch/coverage in Gradle | Yes | No (stay in npm) |
| Phases | 6 | 4 |
| Estimated effort | 3 hours | 1.5 hours |

---

## Plan Status: READY FOR IMPLEMENTATION

All blocking and major issues have been addressed. The plan is now:
- Simpler (PARETO principle applied)
- Correct (Docker skip bug fixed)
- Cross-platform verified (Windows testing added)

Full details at: `.ai_out/migrate-test-setup-to-gradle/migrate-test-setup-to-gradle-vscode/PLAN.md`

---

## Quick Reference: What Changes

| File | Action |
|------|--------|
| `build.gradle.kts` | Add ~10 test tasks |
| `package.json` | Update ~10 aggregate scripts to Gradle |
| `scripts/run_vscode_visual_tests_if_not_docker.sh` | Delete |

What stays the same:
- All `npm run` commands work identically
- Individual vitest scripts (`unittest:core:watch`, etc.) unchanged
- vitest configuration files unchanged
- CI pipelines unchanged
