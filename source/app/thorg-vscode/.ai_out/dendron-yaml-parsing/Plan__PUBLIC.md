# Dendron YAML Parsing Implementation Plan

## 1. Overview

**Goal:** Implement Dendron YAML (dendron.yml) parsing in Thorg TypeScript codebase, focusing on vault parsing with simplified output (name + fsPath).

**Approach:** Follow PARETO's principle - deliver 80% of value with a simple, focused implementation.

## 2. Layer Decision

**Target Layer:** `thorg-core-ts`

**Rationale:**
- Requires file I/O (NodeJS `fs` module)
- Follows existing patterns (`JsonFile`, `AsgardFile`, `WorkspaceFinder`)
- Stays consistent with layer architecture (file operations in `thorg-core-ts`)

## 3. Dependencies

### New Dependency: `js-yaml`

Add to root `package.json`:
```json
{
  "dependencies": {
    "js-yaml": "^4.1.0"
  },
  "devDependencies": {
    "@types/js-yaml": "^4.0.9"
  }
}
```

**Why js-yaml?**
- Same library used by Dendron (proven compatibility)
- Well-maintained, TypeScript support via DefinitelyTyped
- Simple API: `yaml.load(string)` returns parsed object

## 4. File Structure

```
thorg-core-ts/src/core/dendron/
  index.ts                           # Barrel export
  DendronYamlFile.ts                 # Main parsing class
  DendronYamlFile.test.ts            # Unit tests
  DendronYamlFile.integtest.ts       # Integration tests (real file I/O)
  data/
    index.ts                         # Barrel export
    DendronVaultEntry.ts             # Simplified vault data type
    DendronYamlRawTypes.ts           # Raw YAML structure types (internal)
  exception/
    index.ts                         # Barrel export
    DendronYamlError.ts              # Parsing error class
  constants/
    index.ts                         # Barrel export
    DendronYamlConstants.ts          # Path constants
```

## 5. Data Types

### 5.1 DendronVaultEntry (Public API - Simplified)

```typescript
/**
 * Simplified vault entry from dendron.yml.
 * Contains only the essential fields needed by Thorg.
 */
export interface DendronVaultEntry {
  /**
   * Vault name. If not specified in YAML, derived from fsPath basename.
   */
  readonly name: string;

  /**
   * Filesystem path to vault, relative to workspace root.
   * For self-contained vaults, includes the '/notes' subdirectory.
   */
  readonly fsPath: string;
}
```

### 5.2 RawDendronYaml (Internal - for parsing)

**REVISION:** Simplified to single nested interface per reviewer suggestion.

```typescript
/** Raw top-level dendron.yml structure for parsing */
interface RawDendronYaml {
  workspace?: {
    vaults?: Array<{
      fsPath: string;
      name?: string;
      selfContained?: boolean | string;
    }>;
  };
}
```

## 6. Constants

```typescript
// DendronYamlConstants.ts
export const DendronYamlConstants = {
  /** File name for the dendron configuration */
  FILE_NAME: 'dendron.yml',

  /** Workspace section key */
  WORKSPACE: 'workspace',

  Workspace: {
    /** Vaults array key */
    VAULTS: 'vaults',
  },

  Vault: {
    /** Filesystem path key */
    FS_PATH: 'fsPath',
    /** Self-contained flag key */
    SELF_CONTAINED: 'selfContained',
    /** Subdirectory for notes in self-contained vaults */
    NOTES_SUBDIR: 'notes',
  },
} as const;
```

## 7. Error Handling

**REVISION:** Removed redundant `reason` field. Use descriptive `message` instead (DRY principle).

```typescript
// DendronYamlError.ts
import { FileError, FileErrorOptions } from '../file/exception/FileError';

/**
 * Error thrown when parsing dendron.yml fails.
 * 
 * Use descriptive messages: "Failed to parse dendron.yml: missing workspace.vaults array"
 */
export class DendronYamlError extends FileError {
  constructor(opts: FileErrorOptions) {
    super(opts);
    this.name = DendronYamlError.name;
    Object.setPrototypeOf(this, DendronYamlError.prototype);
  }
}
```

**Rationale for keeping custom error class:**
- Enables type discrimination (`instanceof DendronYamlError`)
- Follows pattern of other specific error types
- Minimal overhead

## 8. Main Implementation

```typescript
// DendronYamlFile.ts
import * as yaml from 'js-yaml';
import * as path from 'path';
import { AsgardFile } from '../file/file/AsgardFile';
import { FilePath } from '../file/path/FilePath';
import { DendronVaultEntry } from './data/DendronVaultEntry';
import { DendronYamlError } from './exception/DendronYamlError';
import { DendronYamlConstants } from './constants/DendronYamlConstants';

export class DendronYamlFile extends AsgardFile {
  constructor(filePath: FilePath) {
    super(filePath);
  }

  /**
   * Reads and parses the dendron.yml file, extracting vault entries.
   *
   * @returns Array of simplified vault entries (name + fsPath)
   * @throws DendronYamlError if parsing fails or workspace.vaults is missing
   */
  async getVaults(): Promise<DendronVaultEntry[]> {
    const content = await this.readText();

    let parsed: unknown;
    try {
      parsed = yaml.load(content);
    } catch (error) {
      throw new DendronYamlError({
        message: 'Failed to parse YAML syntax',
        filePath: this.path,
        cause: error instanceof Error ? error : new Error(String(error)),
      });
    }

    return this.extractVaults(parsed);
  }

  private extractVaults(parsed: unknown): DendronVaultEntry[] {
    if (!this.isValidYamlStructure(parsed)) {
      throw new DendronYamlError({
        message: 'Invalid dendron.yml: expected object at root',
        filePath: this.path,
      });
    }

    const workspace = parsed.workspace;
    if (!workspace || typeof workspace !== 'object') {
      throw new DendronYamlError({
        message: 'Invalid dendron.yml: missing workspace section',
        filePath: this.path,
      });
    }

    const vaults = (workspace as Record<string, unknown>).vaults;
    if (!Array.isArray(vaults)) {
      throw new DendronYamlError({
        message: 'Invalid dendron.yml: missing or invalid workspace.vaults array',
        filePath: this.path,
      });
    }

    return vaults.map((vault, index) => this.parseVaultEntry(vault, index));
  }

  /**
   * Type guard for basic YAML structure validation.
   */
  private isValidYamlStructure(parsed: unknown): parsed is Record<string, unknown> {
    return typeof parsed === 'object' && parsed !== null;
  }

  private parseVaultEntry(vault: unknown, index: number): DendronVaultEntry {
    if (!this.isValidYamlStructure(vault)) {
      throw new DendronYamlError({
        message: `Invalid vault entry at index [${index}]: expected object`,
        filePath: this.path,
      });
    }

    const fsPath = vault[DendronYamlConstants.Vault.FS_PATH];
    if (typeof fsPath !== 'string' || fsPath.trim() === '') {
      throw new DendronYamlError({
        message: `Invalid vault entry at index [${index}]: missing or empty fsPath`,
        filePath: this.path,
      });
    }

    const isSelfContained = this.parseSelfContained(vault);
    const resolvedPath = isSelfContained
      ? path.join(fsPath, DendronYamlConstants.Vault.NOTES_SUBDIR)
      : fsPath;

    return {
      name: this.deriveName(vault, fsPath),
      fsPath: resolvedPath,
    };
  }

  private parseSelfContained(vault: Record<string, unknown>): boolean {
    const value = vault[DendronYamlConstants.Vault.SELF_CONTAINED];
    if (value === true) return true;
    if (typeof value === 'string' && value.toLowerCase() === 'true') return true;
    return false;
  }

  private deriveName(vault: Record<string, unknown>, fsPath: string): string {
    const nameValue = vault['name'];
    if (typeof nameValue === 'string' && nameValue.trim() !== '') {
      return nameValue.trim();
    }
    return path.basename(fsPath);
  }

  /**
   * Factory method to create DendronYamlFile from workspace directory.
   * This is the recommended way to instantiate.
   */
  static fromWorkspaceDirectory(workspaceDir: FilePath): DendronYamlFile {
    const dendronYmlPath = workspaceDir.resolve(DendronYamlConstants.FILE_NAME);
    return new DendronYamlFile(dendronYmlPath);
  }
}
```

## 9. ValType Additions

**REVISION:** Deferred per PARETO principle.

ValType additions (`VAULT_PATHS`, `VAULT_CONFIG_ENTRY`) are **deferred** until structured logging is actually needed. Currently no `Out` logging is required for this simple parsing implementation.

**Future:** When logging is added, include `OutFactory` in constructor and add appropriate ValTypes.

## 10. Testing Strategy

### 10.1 Unit Tests (DendronYamlFile.test.ts)
- Parse basic vault entry with name and fsPath
- Derive name from fsPath when name is not provided
- Append /notes for self-contained vaults
- Handle selfContained as boolean true
- Handle selfContained as string "true"
- Handle multiple vaults
- **Throw DendronYamlError for missing workspace section**
- **Throw DendronYamlError for missing vaults array**
- Throw DendronYamlError for invalid vault entries

### 10.2 Integration Tests (DendronYamlFile.integtest.ts)
- Read and parse actual dendron.yml file
- Throw when file does not exist
- Throw for malformed YAML

## 11. Implementation Sequence

1. **Add dependencies** - `js-yaml` and `@types/js-yaml`
2. **Create directory structure** - `thorg-core-ts/src/core/dendron/...`
3. **Implement core files together** (interdependent):
   - `DendronYamlConstants.ts`
   - `DendronVaultEntry.ts` + raw types
   - `DendronYamlError.ts`
   - `DendronYamlFile.ts`
4. **Write unit tests** - `DendronYamlFile.test.ts`
5. **Write integration tests** - `DendronYamlFile.integtest.ts`
6. **Wire up exports** - All index.ts files
7. **Run compile and test** - `./compile.sh && npm run test`

## 12. Future Extensions (Not in Scope - per PARETO)

- `visibility` field
- `sync` settings
- `remote` git configuration
- `seed` vault handling
- Schema validation with Zod
- Structured logging with `OutFactory`

## 13. Key Reference Files

- `thorg-core-ts/src/core/file/file/JsonFile.ts` - Pattern for file parsing
- `thorg-core-ts/src/core/file/file/AsgardFile.ts` - Base class
- `thorg-core-ts/src/core/file/exception/FileError.ts` - Error pattern
- Kotlin implementation for selfContained handling reference

---

## Revision History

### v2 (Current) - Response to Review Feedback

**Required Changes Applied:**

1. **Removed `reason` field from `DendronYamlError`** - Now uses descriptive `message` only. Follows DRY principle.

2. **Deferred ValType additions** - Per PARETO, no logging needed for this simple implementation. ValTypes will be added when logging is actually required.

**Optional Improvements Applied:**

1. **Simplified raw type definitions** - Single `RawDendronYaml` interface with nested optional properties.

2. **Added type guard** - `isValidYamlStructure()` method for explicit validation.

**Behavior Decisions:**

1. **Logging:** Deferred per PARETO - add when needed.

2. **Error for missing vaults:** `getVaults()` throws `DendronYamlError` when `workspace.vaults` is missing. Explicit errors are better than silent empty results.

**Implementation Sequence Optimization:**

- Combined steps 3-6 (constants, data types, error, main class) as they are interdependent.
