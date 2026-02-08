# Implementation Plan: Extract Test Helper Methods (SRP Refactoring)

## Analysis of Current State

### LifecycleManagerTestUtil Current Responsibilities

The `LifecycleManagerTestUtil` class currently has **5 distinct responsibilities**:

1. **Lifecycle Manager Creation** - Factory method for creating configured lifecycle managers
2. **Pre-existing Server Management** - Starting servers that simulate already-running instances
3. **Port File Operations** - Writing and deleting port files
4. **Server Shutdown & Cleanup** - Ensuring clean test state by shutting down servers
5. **Test State Coordination** - Coordinating cleanup across multiple resources (actually in TestCleanupState)

### Single Responsibility Principle Violations

The current design violates SRP because:
- Port file operations (write/delete) are mixed with server lifecycle operations
- "ensureCleanState" combines server shutdown logic with port file deletion
- Different test scenarios need different subsets of functionality

## Refactoring Plan

### New Class Structure

I will extract responsibilities into **3 focused classes** (keeping them in the same file for now since they're all test utilities):

#### 1. **LifecycleManagerFactory** (Factory Pattern)
**Single Responsibility:** Create configured ThorgServerLifecycleManager instances for testing

```typescript
class LifecycleManagerFactory {
  static async create(workspace: DirectoryWorkspace): Promise<ThorgServerLifecycleManagerImpl>
}
```

#### 2. **TestServerManager** (Server Operations)
**Single Responsibility:** Manage test server instances (start pre-existing servers for test scenarios)

```typescript
class TestServerManager {
  static async startPreExistingServer(
    workspacePath: string,
    port: number
  ): Promise<{ process: ThorgServerProcess; port: number }>
}
```

#### 3. **PortFileManager** (File I/O Operations)
**Single Responsibility:** Handle port file read/write/delete operations

```typescript
class PortFileManager {
  static async writePortFile(portFilePath: FilePath, port: number): Promise<void>
  static async deletePortFileIfExists(portFilePath: FilePath): Promise<void>
}
```

#### 4. **TestCleanupCoordinator** (Cleanup Orchestration)
**Single Responsibility:** Coordinate cleanup across multiple resources (server + port file)

```typescript
class TestCleanupCoordinator {
  static async ensureCleanState(workspace: DirectoryWorkspace, out: Out): Promise<void>
}
```

### Deprecation of LifecycleManagerTestUtil

According to CLAUDE.md principles:
> **Clean Changes: Avoid @Deprecated** - Refactor directly rather than marking code as @Deprecated

I will **completely replace** `LifecycleManagerTestUtil` with the new focused classes and update all usages in the test file in a single commit.

## Implementation Steps

1. **Create new focused classes** in `LifecycleManagerTestUtil.testutil.ts`:
   - LifecycleManagerFactory
   - TestServerManager
   - PortFileManager
   - TestCleanupCoordinator

2. **Update test file** (`ThorgServerLifecycleManagerImpl.AllScenarios.integtest.ts`):
   - Replace `LifecycleManagerTestUtil.createLifecycleManager` → `LifecycleManagerFactory.create`
   - Replace `LifecycleManagerTestUtil.startPreExistingServer` → `TestServerManager.startPreExistingServer`
   - Replace `LifecycleManagerTestUtil.writePortFile` → `PortFileManager.writePortFile`
   - Replace `LifecycleManagerTestUtil.deletePortFileIfExists` → `PortFileManager.deletePortFileIfExists`
   - Replace `LifecycleManagerTestUtil.ensureCleanState` → `TestCleanupCoordinator.ensureCleanState`

3. **Remove old class** - Delete `LifecycleManagerTestUtil` entirely (no deprecation)

4. **Run tests** to ensure no regressions

5. **Commit** with descriptive message

## Benefits of This Approach

### Improved Testability
- Each class has a single, clear purpose
- Easier to mock/test individual responsibilities

### Better Code Organization
- Related operations grouped together
- Clear naming shows intent

### Enhanced Maintainability
- Changes to port file logic only affect PortFileManager
- Changes to server startup only affect TestServerManager
- No cascading changes across unrelated functionality

### Follows SOLID Principles
- **S**RP: Each class has one reason to change
- **O**CP: Classes can be extended without modification
- **D**IP: All depend on abstractions (FilePath, DirectoryWorkspace, etc.)

## Testing Strategy

- Run `./single_vitest.sh ThorgServerLifecycleManagerImpl.AllScenarios.integtest.ts`
- Verify all 8 test scenarios still pass:
  - Scenario 1: Clean start
  - Scenario 2: Shutdown existing and start new
  - Scenario 5: Stale port file
  - Edge cases: Invalid port, empty port, multiple calls, restart, shutdown

## Risk Mitigation

- All changes are in test utilities (no production code affected)
- Test file acts as integration test for the refactoring
- Small, focused classes are easier to verify correctness
- No behavioral changes - only organizational improvements
