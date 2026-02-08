# Task: Rename Vault ID Prefix vid_ to vaultid_

## Status: COMPLETED

## Plan

**Goal**: Change vault ID prefix from `vid_` to `vaultid_` for better readability.

**Steps**:
1. [x] Read all 4 files to understand context
2. [x] Update VaultIdProviderImpl.kt - change prefix string
3. [x] Update VisitHistoryFileLocatorIntegTest.kt - change assertion prefix
4. [x] Update visit-history.file.location.md - change directory tree and description
5. [x] Update SYSTEM_NAME_CONFIG_CONSTANTS.ts - change example path and recalculate character counts
6. [x] Verify no remaining `vid_` references in codebase
7. [x] Run integration test - BUILD SUCCESSFUL

## Decisions
- Character count calculation: `vaultid_` is 8 chars vs `vid_` is 4 chars = +4 chars. So 108 -> 112, and 260-108=152 -> 260-112=148.
