# PLAN_REVIEWER Private Notes

## Review Session: Phase 5 Enforcement and Packaging

### Key Observations

1. **ESLint Configuration**: The codebase uses `.eslintrc.js` (legacy format), not `eslint.config.js` (flat config). The plan correctly identifies this and works with the existing format.

2. **Existing Helper Class**: `ThorgCoreSharedTS` already exists with comprehensive Node.js module restrictions. The plan correctly extends this rather than duplicating.

3. **Package Names**: The plan uses the new `@thorg/*` package names from recent workspace setup (e.g., `@thorg/core`, `@thorg/kotlin-core-nodejs`).

4. **thorg-core-shared-ts Already Covered**: Looking at `.eslintrc.js` lines 105-133, `thorg-core-shared-ts` already has full Node.js restriction coverage.

### Gap Analysis

1. **Missing Package**: Task mentions `@thorg/kotlin-core-shared` as browser-safe but plan doesn't address it. However, looking at the workspaces in `package.json`, `kotlin-libs/thorgCoreShared` is a KotlinJS output directory - ESLint may not be appropriate for these generated files.

2. **CI Pipeline**: Task acceptance criteria includes "CI pipeline includes dependency version check" but the plan doesn't address CI integration. However, adding the `check:deps` script is the core requirement; CI integration can be a separate follow-up.

3. **VSCE Location**: Task mentions both `package.json` scripts AND `build.sh` should use `--no-dependencies`. The plan only addresses `build.gradle.kts`. Need to verify if `build.sh` also needs updating.

4. **Periodic Deduplication**: Task section 4 mentions `npm dedupe` but plan doesn't address it. This is likely intentional as it's marked as optional.

### Technical Verification

1. **ESLint Override Structure**: The proposed overrides follow the existing pattern in `.eslintrc.js`. Structure is correct.

2. **build.gradle.kts**: Line 62 is exactly where `vscePackageArgs` is defined. The plan correctly identifies this.

3. **thorg-presentation Override**: Currently exists (lines 158-179) but DOES NOT have Node.js restrictions. The plan correctly identifies this gap.

### Risk Assessment

- **Low Risk**: ESLint changes are additive and follow existing patterns
- **Medium Risk**: Existing code might have violations that need fixing
- **Low Risk**: VSCE `--no-dependencies` is a standard fix for workspace compatibility

### Questions/Concerns

1. Should the plan verify that existing code passes the new lint rules before implementation?
2. Is there a need to update any CI scripts beyond adding the `check:deps` script?

