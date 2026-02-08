# Walkthrough Documentation - Human Decisions

## Decisions Made

### 1. First-Run Auto-Open Behavior
**Decision**: Auto-open on first installation only (NOT on each initialization)
- Use persistence mechanism to track first-run state

### 2. Walkthrough Scope
**Decision**: B) Comprehensive (10+ steps)
- Include light setting mentions
- Include filters like visit history

### 3. Visual Media
**Decision**: A) Text/Markdown only

### 4. PackageJsonUpdater Integration
**Decision**: A) Manual in package.json

### 5. Note IDs Verification
**Decision**: Confirmed - anything under t.ext will be auto-verified on publish

### 6. Completion Events
- "Quick Search" step → completes on `thorg.search.quick.all`
- "Visit History Search" step → completes on `thorg.search.quick.visited-since.yesterday`
- "Register Vault" step → completes on `thorg.workspace.vault.register`

### 7. Step Titles & Order (Revised)
1. "Welcome to Thorg"
2. "Notes: Your Building Blocks"
3. "Hierarchical Organization"
4. "Vaults and Workspaces"
5. "Visit History"
6. "Quick Search"

Note: Visit History moved before Quick Search to establish the concept before showing search.
