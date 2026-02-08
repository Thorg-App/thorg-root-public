# Move EventSystem to PreMicronautFactory

## Overview

This planning document describes moving EventSystem initialization from ThorgKernelBuilder (Micronaut timing) to PreMicronautFactory (pre-Micronaut timing) to enable early component access to event emission capabilities.

## Problem Statement

Components created in PreMicronautFactory (like OutConsumer) may need to emit events during initialization, but EventSystem is not available until ThorgKernelBuilder runs (during Micronaut bean initialization).

## Solution

Move both EventSystem and its dependency TopCoroutineScope to PreMicronautFactory, making them available through PreMicronautStartupData.

## Planning Documents

### Core Documents

1. **PLANNER__PRIVATE.md** - Internal planning state, research findings, and decision-making process
2. **PLANNER__PUBLIC.md** - High-level summary for stakeholders
3. **detailed_implementation_plan.md** - Step-by-step implementation guide with code changes
4. **architecture_decisions.md** - ADR documenting the design decisions and rationale

### How to Use These Documents

**If you're implementing this change:**
- Start with `detailed_implementation_plan.md` for the step-by-step guide
- Reference `architecture_decisions.md` to understand why decisions were made
- Refer to `PLANNER__PRIVATE.md` for detailed research context

**If you're reviewing this plan:**
- Read `PLANNER__PUBLIC.md` for the high-level approach
- Review `architecture_decisions.md` for rationale
- Check `detailed_implementation_plan.md` for implementation details

**If you're maintaining this code later:**
- `architecture_decisions.md` explains the lifecycle and initialization order
- `PLANNER__PRIVATE.md` contains the original research and alternatives considered

## Key Design Principles Followed

- **KISS**: Simple refactoring, no over-engineering
- **PARETO**: 80% benefit with 20% effort - addresses core need without unnecessary complexity
- **DRY**: No duplication of initialization logic
- **SRP**: Clear responsibilities for each component
- **NO-HACKS**: Clean, proper solution with explicit lifecycle management

## Quick Facts

**Complexity**: Low - straightforward refactoring

**Risk Level**: Low - well-understood dependencies, clear initialization order

**Files Modified**: 6 files
1. PreMicronautFactory.kt (create instances)
2. ThorgKernelBuilder.kt (receive instances)
3. ServerThorgAppFactory.kt (pass instances)
4. ShutdownCleanupListener.kt (explicit closing)
5. ThorgKernelImpl.kt (remove EventSystem close)
6. TF.kt (test factory updates if needed)

**Testing Strategy**: 
- Compile all modules
- Run full test suite (`./gradlew jvmTest`)
- Manually verify server startup and shutdown
- Check log output for correct initialization sequence

## Implementation Status

**Status**: PLANNING COMPLETE - Ready for implementation

**Next Step**: Implementation phase

## Questions or Issues?

Refer to `PLANNER__PRIVATE.md` for detailed research context, or review the architecture decisions document for design rationale.
