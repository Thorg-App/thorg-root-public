# Test Strategy (Revised)

## Test Files

```
thorgCore/src/jvmTest/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/
  DendronVaultConfigReaderImplTest.kt
  DendronMigratorImplTest.kt
```

## Testing Approach

### Dual Strategy: Unit Tests + Integration Tests

1. **Unit Tests with Inline YAML** - Fast, self-documenting, flexible for edge cases
2. **Integration Tests with GitDrivenTester** - Real-world validation with actual repo data

---

## DendronVaultConfigReaderImplTest

### Unit Tests (Inline YAML)

```kotlin
describe("DendronVaultConfigReaderImpl") {
    describe("GIVEN inline YAML") {
        it("THEN parses single vault correctly") {
            val yamlContent = """
                workspace:
                  vaults:
                    - fsPath: notes
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            val vaults = reader.readVaultEntries()

            vaults.size shouldBe 1
            vaults[0].fsPath shouldBe "notes"
        }

        it("THEN parses multiple vaults preserving order") {
            val yamlContent = """
                workspace:
                  vaults:
                    - fsPath: vault1
                    - fsPath: vault2
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            val vaults = reader.readVaultEntries()

            vaults.size shouldBe 2
            vaults[0].fsPath shouldBe "vault1"
            vaults[1].fsPath shouldBe "vault2"
        }

        it("THEN appends /notes for self-contained vault") {
            val yamlContent = """
                workspace:
                  vaults:
                    - fsPath: myVault
                      selfContained: true
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            val vaults = reader.readVaultEntries()

            vaults[0].fsPath shouldBe "myVault/notes"
        }

        it("THEN handles mixed vaults correctly") {
            val yamlContent = """
                workspace:
                  vaults:
                    - fsPath: regular
                    - fsPath: contained
                      selfContained: true
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            val vaults = reader.readVaultEntries()

            vaults[0].fsPath shouldBe "regular"
            vaults[1].fsPath shouldBe "contained/notes"
        }

        it("THEN throws for missing vaults section") {
            val yamlContent = """
                workspace:
                  someOther: value
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            shouldThrow<DendronYamlParseException> {
                reader.readVaultEntries()
            }
        }

        it("THEN throws for invalid vault entry") {
            val yamlContent = """
                workspace:
                  vaults:
                    - notFsPath: value
            """.trimIndent()
            val yamlFile = yamlFileFromString(yamlContent)
            val reader = DendronVaultConfigReaderImpl(yamlFile, NoOpOutFactory())

            shouldThrow<DendronYamlParseException> {
                reader.readVaultEntries()
            }
        }
    }
}
```

### Integration Tests (GitDrivenTester)

```kotlin
describe("GIVEN GitDrivenTester repo").config(enabledIf = { isIntegTestEnabled() }) {
    it("SHOULD parse single regular vault (commit 1532e79)") {
        val (_, reader) = setupReaderForCommit("1532e79")

        val vaults = reader.readVaultEntries()

        vaults.size shouldBe 1
        vaults[0].fsPath shouldBe "vault1"
    }

    it("SHOULD parse two regular vaults (commit f5987b7)") {
        val (_, reader) = setupReaderForCommit("f5987b7")

        val vaults = reader.readVaultEntries()

        vaults.size shouldBe 2
        vaults[0].fsPath shouldBe "vault1"
        vaults[1].fsPath shouldBe "vault2"
    }

    it("SHOULD handle mixed vaults: regular + self-contained (commit 33d4a09)") {
        val (_, reader) = setupReaderForCommit("33d4a09")

        val vaults = reader.readVaultEntries()

        vaults.size shouldBe 2
        vaults[0].fsPath shouldBe "simpleVault1"
        vaults[1].fsPath shouldBe "dependencies/localhost/selfContainedVault1/notes"
    }
}
```

---

## DendronMigratorImplTest

### Unit Tests (Mocked Reader)

```kotlin
describe("DendronMigratorImpl") {
    describe("GIVEN mock reader returns vaults") {
        it("THEN writes all vaults to workspace_config.json") {
            val mockReader = mockk<DendronVaultConfigReader> {
                coEvery { readVaultEntries() } returns listOf(
                    DendronVaultEntry("notes"),
                    DendronVaultEntry("projects/work")
                )
            }
            val tempDir = createTempWorkspaceDirectory()
            val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json"))
            val migrator = DendronMigratorImpl(NoOpOutFactory())

            migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

            val result = configJson.read()
            result.vaults.keys shouldContainExactly setOf("notes", "projects/work")
        }

        it("THEN creates empty vaults map for empty vault list") {
            val mockReader = mockk<DendronVaultConfigReader> {
                coEvery { readVaultEntries() } returns emptyList()
            }
            val tempDir = createTempWorkspaceDirectory()
            val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json"))
            val migrator = DendronMigratorImpl(NoOpOutFactory())

            migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

            val result = configJson.read()
            result.vaults shouldBe emptyMap()
        }

        it("THEN creates .thorg/data directory if not exists") {
            val mockReader = mockk<DendronVaultConfigReader> {
                coEvery { readVaultEntries() } returns listOf(DendronVaultEntry("notes"))
            }
            val tempDir = createTempWorkspaceDirectory(createThorgDir = false)
            val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json"))
            val migrator = DendronMigratorImpl(NoOpOutFactory())

            tempDir.thorg.dataDir.file.exists() shouldBe false

            migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

            tempDir.thorg.dataDir.file.exists() shouldBe true
        }
    }
}
```

---

## Test Utilities

### yamlFileFromString

Create a test utility to construct `YamlFile` from inline YAML string:

```kotlin
// In test utilities
suspend fun yamlFileFromString(yamlContent: String): YamlFile {
    val tempFile = createTempFile("dendron", ".yml")
    tempFile.writeText(yamlContent)
    return yamlMapper.fromYamlFile(file(tempFile))
}
```

### createTempWorkspaceDirectory

Create a test utility for temporary workspace directories:

```kotlin
fun createTempWorkspaceDirectory(createThorgDir: Boolean = true): DirectoryWorkspace {
    val tempDir = Files.createTempDirectory("workspace-test").toFile()
    if (createThorgDir) {
        File(tempDir, ".thorg/data").mkdirs()
    }
    return DirectoryWorkspace(directory(tempDir.absolutePath))
}
```
