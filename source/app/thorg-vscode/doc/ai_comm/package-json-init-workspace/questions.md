# Questions: PreInitializerServerIndependentCommandFactory

## Status: No Blocking Questions

The requirements are clear and the solution follows established patterns in the codebase.

---

## Clarifications Made (Self-Answered)

### Q1: Should we add unit tests for the new factory?
**Answer**: Yes, follow project patterns. Create `PreInitializerServerIndependentCommandFactory.test.ts` with basic verification.

### Q2: Should the factory method be named `getPreInitializerCommands()` or `getCommands()`?
**Answer**: Use `getPreInitializerCommands()` to match the naming pattern:
- `ServerIndependentCommandFactory.getThorgServerIndependentCommands()`
- `ServerDependentCommandFactory.getThorgServerDependentCommands()`

### Q3: Where should the new factory file be placed?
**Answer**: `src/vscode/startup/commandFactory/PreInitializerServerIndependentCommandFactory.ts` - alongside existing factories.

---

## Future Considerations (Not Blocking)

### Q: What other commands might go in this factory in the future?
Potential candidates for pre-init commands:
- "Show Thorg Logs" - useful when initialization fails
- "Report Bug" - useful when initialization fails  
- "Check Thorg Status" - useful for debugging

These are not blocking for current implementation.
