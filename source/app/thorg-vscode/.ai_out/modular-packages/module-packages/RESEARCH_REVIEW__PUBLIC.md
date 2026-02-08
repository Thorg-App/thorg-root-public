# Research Review: TypeScript Monorepo Best Practices

## Overall Assessment: APPROVE

The research is comprehensive, well-organized, and provides actionable recommendations that align with the design document and project constraints.

---

## Strengths

1. **Thorough coverage of research questions** - All 7 research questions are addressed with concrete recommendations, code examples, and trade-off analysis.

2. **Strong alignment with thorg-vscode context** - The research correctly identifies that npm workspaces + TypeScript project references is the right approach given:
   - Already using npm and webpack
   - Already bundles via webpack (avoids hoisting issues)
   - Medium-sized project (no need for Turborepo/Nx overhead)
   - Existing TypeScript project references

3. **Practical, actionable recommendations** - The "Best Practices Checklist" provides clear prioritization (Essential / Recommended / Nice to Have), making implementation straightforward.

4. **Good source quality** - Sources are current (2025-2026 references for package manager comparisons) and include official documentation, reputable blogs, and relevant GitHub issues.

---

## Critical Issues

None. The research is sufficient to proceed.

---

## Suggestions

### **[SUGGESTION]** Add explicit note about `workspace:*` npm version requirement

- **Issue**: The research mentions `workspace:*` syntax but doesn't clarify that npm v7+ is required. The design document assumes this but doesn't state it.
- **Impact**: Low - project likely already uses npm v7+, but explicit documentation prevents confusion.
- **Recommendation**: Add a note: "npm v7+ required for workspace protocol support"

### **[SUGGESTION]** Clarify KotlinJS Gradle build script changes

- **Issue**: Open question #1 mentions the Gradle package name change but doesn't provide concrete next steps.
- **Impact**: Medium - this is a cross-team/cross-technology concern that may need coordination.
- **Recommendation**: Flag this as a "prerequisite task" before migration Phase 2, and suggest the Gradle script modification needed (update `name` field in generated `package.json`).

### **[SUGGESTION]** Address test isolation question more definitively

- **Issue**: Open question #4 asks whether each package should have independent tests or continue root-level orchestration.
- **Impact**: Low - either approach works, but decision should be documented.
- **Recommendation**: Recommend root-level orchestration with per-package scripts for isolation when needed. This maintains simplicity while allowing flexibility.

---

## Design Document Gaps

### Alignment Check: Design Document vs. Research Best Practices

| Aspect | Design Document | Research Best Practice | Status |
|--------|-----------------|----------------------|--------|
| Package manager | npm workspaces | npm workspaces (with pnpm as future option) | ALIGNED |
| Naming convention | `@thorg/*` scope | Scoped names recommended | ALIGNED |
| TypeScript project references | Maintained | Should be combined with workspaces | ALIGNED |
| Browser-safe enforcement | ESLint `no-restricted-imports` | Same, plus `eslint-plugin-import` option | ALIGNED |
| Version sync | `overrides` + CI check | Same | ALIGNED |
| vsce compatibility | Not explicitly addressed | `--no-dependencies` flag needed | GAP |
| `exports` field | Present in template | Recommended | ALIGNED |
| Webview as non-workspace | Correct decision | Confirmed as correct | ALIGNED |

### Specific Gap: vsce `--no-dependencies` Flag

- **Issue**: The design document does not mention the `--no-dependencies` flag for `vsce package` and `vsce publish` commands.
- **Impact**: High - without this flag, vsce will fail with workspace symlinks.
- **Recommendation**: Add to design document Migration Phase 2 or 3:
  ```json
  {
    "scripts": {
      "package": "vsce package --no-dependencies",
      "publish": "vsce publish --no-dependencies"
    }
  }
  ```

### Minor Gap: Node.js modules list completeness

- **Issue**: The ESLint `nodeBuiltins` array in both documents includes `node:*` as a string in the array, but the `patterns` configuration handles it separately.
- **Impact**: Low - the `patterns: ['node:*']` handles this correctly; the array entry is redundant.
- **Recommendation**: Remove `'node:*'` from the `nodeBuiltins` array since it's already in `patterns`.

---

## Layering Diagram Alignment Check

The design document's dependency graph aligns with the layering diagram constraints from CLAUDE.md:

| Layer | Design Document | CLAUDE.md Constraint | Status |
|-------|-----------------|---------------------|--------|
| `@thorg/core-shared` | browser-safe, no internal deps | browser-safe | ALIGNED |
| `@thorg/core` | Node.js, depends on core-shared | NodeJS, depends on core-shared + kotlinMP-thorgCoreNodeJS | ALIGNED |
| `@thorg/presentation` | browser-safe, depends on core-shared | browser-safe, depends on core-shared | ALIGNED |
| `@thorg/vscode-shared` | browser-safe | browser-safe (messaging between VSCode and webview) | ALIGNED |
| KotlinJS packages | Correctly split into shared (browser) and nodejs | Matches kotlin-libs structure | ALIGNED |
| Webview | Not a workspace, consumes browser-safe packages | Browser context, correct | ALIGNED |

No misalignment detected between design document and layering diagram.

---

## Verdict: APPROVE

The research is comprehensive, accurate, and well-aligned with the design document. The design document itself follows best practices with one notable gap (vsce `--no-dependencies` flag) that should be addressed before implementation.

**Recommended actions before proceeding:**
1. Add `--no-dependencies` flag to vsce commands in design document
2. Document npm v7+ requirement
3. Plan KotlinJS Gradle script update as a prerequisite task

The research provides sufficient foundation for implementation.
