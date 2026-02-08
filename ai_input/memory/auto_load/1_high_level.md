## Project Overview

Thorg is a Personal Knowledge Management (PKM) tool similar to Dendron & Obsidian. It's a local-first application that allows users to manage their personal knowledge.

## Repository Structure

The repository is organized as a monorepo with several key components:

- `/source/libraries/kotlin-mp/` - Kotlin MultiPlatform libraries (server backing the extension and core logic).
- `/source/app/thorg-vscode/` - VSCode extension in Typescript.
- `/dendron_notes/thorg-vault` - Project documentation as Dendron notes

## Operating Systems
All Desktop Operating Systems: Windows, MacOS, Linux.

## Notes
- <IMPORTANT>Anchor Points: @AnchorPoint("anchor_point.ID") - Keep exact same ID when moving/modifying code (only delete when code fully removed)</IMPORTANT>

## High level principles
### Light Client & Push logic down to the lowest allowed layer
VSCode TS → VSCode-agnostic → thorg-server → KMP libraries → asgard libraries → commonMain

### Library Dependency Constraints
**Allowed:**
- ✅ `thorg` → `asgard`
- ✅ `NodeJS` → `Shared`

**Not Allowed:**
- ❌ `asgard` → `thorg` (asgard must NOT depend on thorg)
- ❌ `Shared` → `NodeJS` (Shared modules must NOT depend on NodeJS)

- `KotlinJS` is only consumed by `thorg-vscode`
  - Changes to KotlinJS package names/structure only need to coordinate with thorg-vscode
  - No external consumers or backward compatibility concerns for JS outpu

### Model Layer for Business Logic
Most new business logic should live in the **model** layer (`kernel/itnernalApi/` interfaces, `kernel/impl/internalApi/` implementations). Controllers in `controller/` are **thin wrappers** that route HTTP requests to model methods via `thorgKernel.api.*`.