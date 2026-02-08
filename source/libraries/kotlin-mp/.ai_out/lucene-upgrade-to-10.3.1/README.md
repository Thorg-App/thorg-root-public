# Lucene Upgrade Planning Documents

## Quick Start

**Goal**: Upgrade Apache Lucene from 7.3.0 to 10.3.1

**Start Here**: Read [plan_main.md](./plan_main.md) for executive overview

**Key Decision**: [01_approach_comparison.md](./01_approach_comparison.md) - Recommends direct upgrade (2-4 hours)

---

## Document Structure

```
📋 plan_main.md                    ← START HERE - Executive overview
│
├── 📊 PLANNER__PUBLIC.md          ← Summary for all roles
│
├── 🔒 PLANNER__PRIVATE.md         ← Internal planner context (do not read)
│
├── 🎯 01_approach_comparison.md   ← 5 approaches evaluated (DECISION REQUIRED)
│
├── 🔬 02_research_findings.md     ← Breaking changes analysis (detailed)
│
├── 🛠️ 03_implementation_steps.md   ← Step-by-step guide (FOR IMPLEMENTER)
│
├── 🧪 04_testing_strategy.md      ← Testing plan (FOR TESTER)
│
└── ⚠️ 05_risk_mitigation.md        ← Risk assessment and mitigation
```

---

## For Human Review

### Read These First
1. [plan_main.md](./plan_main.md) - Overview (5 min read)
2. [PLANNER__PUBLIC.md](./PLANNER__PUBLIC.md) - Summary (5 min read)
3. [01_approach_comparison.md](./01_approach_comparison.md) - Decision point (10 min read)

### Decisions Needed
- **Approve recommended approach?** (Direct upgrade to 10.3.1)
- **Index migration strategy?** (Keep existing vs. reindex)

---

## For Implementer

### Read These
1. [03_implementation_steps.md](./03_implementation_steps.md) - Detailed guide
2. [02_research_findings.md](./02_research_findings.md) - Context on changes
3. [05_risk_mitigation.md](./05_risk_mitigation.md) - What could go wrong

### Quick Summary
- **3 files to update**: gradle/libs.versions.toml + 2 build.gradle.kts files
- **1 code change**: `maybeRefresh()` → `maybeRefreshBlocking()` (1 line)
- **25+ files**: IDE auto-fix imports
- **Estimated time**: 2-4 hours

---

## For Tester

### Read These
1. [04_testing_strategy.md](./04_testing_strategy.md) - Testing plan
2. [05_risk_mitigation.md](./05_risk_mitigation.md) - Failure scenarios

### Success Criterion
✅ **PRIMARY**: `NoteUpdatesSanityCheckIntegTest` passes

---

## Key Findings

### Risk Level: **LOW** ✅
- Only 2 code changes required
- Thorg uses stable, high-level APIs
- Lucene maintains strong backward compatibility

### Estimated Effort: **2-4 hours**

### Benefits
- ✅ Official Maven Central artifacts
- ✅ 7+ years of security updates
- ✅ Performance improvements
- ✅ Removes custom build maintenance

---

## Quick Reference

### Files to Change
1. `gradle/libs.versions.toml` - Version + group ID + artifact name
2. `thorgCore/thorgCore.build.gradle.kts` - Artifact reference
3. `thorgSandbox/thorgSandbox.build.gradle.kts` - Artifact reference
4. `thorgCore/.../LuceneSearchExecutorImpl.kt` - Method rename (1 line)

### Maven Artifacts (New)
- `org.apache.lucene:lucene-core:10.3.1`
- `org.apache.lucene:lucene-analysis-common:10.3.1`
- `org.apache.lucene:lucene-queryparser:10.3.1`

### Breaking Changes (Summary)
- ✅ Module renamed: `analyzers-common` → `analysis-common`
- ✅ Method renamed: `maybeRefresh()` → `maybeRefreshBlocking()`
- ✅ Everything else: Compatible

---

## Planning Complete ✅

**Status**: Ready for human review and implementation

**Next Steps**:
1. Human reviews and approves approach
2. Implementer executes [03_implementation_steps.md](./03_implementation_steps.md)
3. Tester validates using [04_testing_strategy.md](./04_testing_strategy.md)

---

*Planning completed: 2025-11-14*  
*Feature: lucene-upgrade-to-10.3.1*  
*Role: PLANNER*
