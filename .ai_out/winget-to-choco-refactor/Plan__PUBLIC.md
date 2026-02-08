# Plan: winget to Chocolatey Refactor

## Status: COMPLETE

## Summary
Replace all winget usages with Chocolatey in Windows Jenkins setup scripts.

## Key Decisions
1. Create `Install-Chocolatey.ps1` as first step in box setup
2. Use standard choco package names: git, temurin, nodejs-lts, cloudflared
3. Maintain idempotency pattern from existing scripts
4. Update all 3 README files for documentation consistency

## Files to Modify
- 1 new file: `Install-Chocolatey.ps1`
- 5 scripts: orchestrator + 4 installers
- 3 READMEs

## Full Plan
See: PLAN.md
