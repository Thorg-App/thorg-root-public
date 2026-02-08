# Dendron Config (dendron.yml) Parsing Analysis

Analysis of how `dendron.yml` gets parsed in the Dendron codebase with focus on Vault parsing.

## 1. YAML Parsing Library

**Library Used:** `js-yaml` version ^4.1.0

**Location:** `packages/common-all/src/yaml.ts`

**Key Details:**
- Imported as `YAML` from "js-yaml"
- Uses `YAML.JSON_SCHEMA` for schema validation
- Wrapped with `neverthrow` for functional error handling (Result type)
- Two core functions exposed:
    - `fromStr(str, overwriteDuplicate?)` - Parses YAML string to object
    - `toStr(data)` - Serializes object to YAML string

```typescript
import YAML from "js-yaml";

const load = fromThrowable(YAML.load, (error) => {
  return new DendronError({
    message: error instanceof YAML.YAMLException
      ? `${error.name}: ${error.message}`
      : `YAMLException`,
    severity: ERROR_SEVERITY.FATAL,
  });
});
```

---

## 2. Vault Configuration Types

**Type Definition Location:** `packages/common-all/src/types/DVault.ts`

### DVault Type (Main Vault Interface)

```typescript
export type DVault = {
  /** Name of vault */
  name?: string;

  /** Visibility setting */
  visibility?: DVaultVisibility;

  /** Filesystem path to vault (REQUIRED) */
  fsPath: string;

  /** Workspace that this vault is part of */
  workspace?: string;

  /** Remote git endpoint configuration */
  remote?: RemoteEndpoint;

  /** User permissions for the vault */
  userPermission?: DPermission;

  /** If enabled, don't apply workspace push commands */
  noAutoPush?: boolean;

  /** Vault sync behavior */
  sync?: DVaultSync;

  /** Id of a seed this vault belongs to */
  seed?: string;

  /** Marks the vault as self-contained */
  selfContained?: boolean;

  /** Published URL endpoint for the vault */
  siteUrl?: string;

  /** Index page for the vault */
  siteIndex?: string;
};
```

### Related Enums & Types

```typescript
// Visibility options
export enum DVaultVisibility {
  PRIVATE = "private",
}

// Sync behavior options
export enum DVaultSync {
  SKIP = "skip",        // Don't sync
  NO_PUSH = "noPush",   // Pull only, no push
  NO_COMMIT = "noCommit", // No auto-commit
  SYNC = "sync",        // Full sync
}

// Permission structure
export type DPermission = {
  read: string[];
  write: string[];
};

// Remote endpoint (currently only git supported)
export type RemoteEndpoint = {
  type: "git";
  url: string;
};
```

### Specialized Vault Types

```typescript
// Self-contained vault (notes in vault/notes subdirectory)
export type SelfContainedVault = Omit<DVault, "selfContained"> & {
  selfContained: true;
};

// Seed-based vault
export type SeedVault = NonOptional<DVault, "seed">;
```

---

## 3. Workspace Configuration with Vaults

**Location:** `packages/common-all/src/types/configs/workspace/DendronWorkspaceConfig.ts`

```typescript
export type DendronWorkspaceConfig = {
  dendronVersion?: string;
  workspaces?: { [key: string]: DendronWorkspaceEntry | undefined };
  seeds?: { [key: string]: DendronSeedEntry | undefined };

  vaults: DVault[];  // <- Array of vault configurations

  hooks?: DHookDict;
  journal: JournalConfig;
  scratch: ScratchConfig;
  task: TaskConfig;
  graph: DendronGraphConfig;
  disableTelemetry?: boolean;
  enableAutoCreateOnDefinition: boolean;
  enableXVaultWikiLink: boolean;
  enableRemoteVaultInit: boolean;
  workspaceVaultSyncMode: VaultSyncMode;
  enableAutoFoldFrontmatter: boolean;
  enableUserTags: boolean;
  enableHashTags: boolean;
  enableFullHierarchyNoteTitle: boolean;
  maxPreviewsCached: number;
  maxNoteLength: number;
  enableEditorDecorations: boolean;
  // ... more
};
```

---

## 4. Config Reading Flow

**Main Flow Location:** `packages/common-all/src/store/ConfigStore.ts`

```typescript
readConfig(wsRoot: URI) {
  return this.readFromFS(this.configPath(wsRoot))
    .andThen((str) => YamlUtils.fromStr(str, true))  // Parse YAML
    .andThen(ConfigUtils.parsePartial);              // Validate with schema
}
```

**Config File Paths:**
| File | Constant | Purpose |
|------|----------|---------|
| `dendron.yml` | `CONSTANTS.DENDRON_CONFIG_FILE` | Main configuration |
| `.dendron.yml` | `CONSTANTS.DENDRON_LOCAL_CONFIG_FILE` | Local overrides |

---

## 5. Schema Validation

**Libraries Used:**
- **zod** version 3.19.1 (schema validation)
- **zod-validation-error** ^0.1.1 (error formatting)

**Location:** `packages/common-all/src/utils/index.ts`

```typescript
static parse(input: unknown): Result<DendronConfig, DendronError> {
  const schema = getDendronConfigSchema();
  return parse(schema, input, "Invalid Dendron Config").map((value) => {
    return _.defaultsDeep(value, ConfigUtils.genDefaultConfig());
  });
}

static parsePartial(input: unknown): Result<DeepPartial<DendronConfig>, DendronError> {
  const schema = getDendronConfigSchema().deepPartial();
  return parse(schema, input, "Invalid partial Dendron config");
}
```

**Schema Definition:**
```typescript
function getDendronConfigSchema() {
  return schemaForType<{ publishing: DendronPublishingConfig }>()(
    z.object({
      version: z.number(),
      dev: z.object({}).passthrough().optional(),
      commands: z.object({}).passthrough(),
      workspace: z.object({}).passthrough(),
      preview: z.object({}).passthrough(),
      publishing: publishingSchema,
      global: z.object({}).passthrough().optional(),
    }).passthrough()
  );
}
```

---

## 6. High-Level Config Service API

**Location:** `packages/common-all/src/service/ConfigService.ts`

| Method | Description |
|--------|-------------|
| `readConfig(wsRoot)` | Reads dendron.yml with defaults applied |
| `readRaw(wsRoot)` | Reads dendron.yml without modifications |
| `writeConfig(wsRoot, payload)` | Writes config to dendron.yml |
| `getConfig(wsRoot, key)` | Gets specific config value by path |
| `updateConfig(wsRoot, key, value)` | Updates specific config value |
| `readOverride(wsRoot, mode)` | Reads local overrides (.dendron.yml) |

**Merge Logic:**
- Workspace-level overrides take precedence over global overrides
- Arrays are concatenated during merge

---

## 7. Vault Utilities

**Location:** `packages/common-all/src/vault.ts`

Key `VaultUtils` methods:

| Method | Purpose |
|--------|---------|
| `getName(vault)` | Gets vault name (seed → name → fsPath basename) |
| `getRelPath(vault)` | Gets relative path to vault notes |
| `getVaultByName(vaults, vname)` | Finds vault by name |
| `getVaultByDirPath(vaults, wsRoot, fsPath)` | Finds vault by directory path |
| `isSelfContained(vault)` | Checks if vault is self-contained |
| `isSeed(vault)` | Checks if vault is from a seed |
| `isRemote(vault)` | Checks if vault has remote configuration |

---

## Summary

| Aspect | Details |
|--------|---------|
| **YAML Parser** | js-yaml ^4.1.0 |
| **Schema Validator** | zod 3.19.1 + zod-validation-error |
| **Error Handling** | neverthrow (Result type) |
| **Vault Array** | `DendronWorkspaceConfig.vaults: DVault[]` |
| **Required Vault Property** | `fsPath` (filesystem path) |
| **Optional Vault Properties** | name, visibility, workspace, remote, sync, seed, selfContained, siteUrl, siteIndex, noAutoPush |
| **Config Version** | Currently v5 (v4 migration support exists) |

### Example dendron.yml vault configuration:

```yaml
version: 5
workspace:
  vaults:
    - fsPath: vault
      name: main-vault
      sync: sync
    - fsPath: docs
      name: documentation
      visibility: private
    - fsPath: external-notes
      name: external
      remote:
        type: git
        url: https://github.com/user/notes.git
      selfContained: true
```
