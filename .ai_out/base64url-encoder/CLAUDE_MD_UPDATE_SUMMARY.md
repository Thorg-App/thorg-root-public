# CLAUDE.md Documentation Update Summary

## Changes Made

### 1. Created: `/source/app/thorg-vscode/thorg-core-shared-ts/CLAUDE.md`
New file documenting that this library is **NodeJS-FREE** and must use `ThorgKotlinMP-thorgCoreShared` (not `ThorgKotlinMP-thorgCoreNodeJS`).

### 2. Updated: `/source/app/thorg-vscode/thorg-core-ts/CLAUDE.md`
Added "Library Constraints" section documenting that this library can use `ThorgKotlinMP-thorgCoreNodeJS`.

## Purpose
These documentation additions prevent future violations where developers might accidentally import NodeJS-dependent Kotlin/JS modules into libraries used by webviews (browser context).

## Key Constraint Summary

| Library | NodeJS | Kotlin/JS Import |
|---------|--------|------------------|
| thorg-core-shared-ts | FREE | `ThorgKotlinMP-thorgCoreShared` |
| thorg-core-ts | OK | `ThorgKotlinMP-thorgCoreNodeJS` |
