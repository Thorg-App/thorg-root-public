## Version Management

All library versions are managed through **Gradle Version Catalog** in `gradle/libs.versions.toml`.

More details on management in **[version_management.md](./doc/claude_md/version_management.md)**

### Highlighted: Critical Version Constraints

⚠️ **Do not upgrade these without review**:

- **KSP**: Must use 1.x (currently 2.1.20-1.0.32), NOT 2.x (incompatible with Micronaut allopen plugin)
- **Micronaut**: Plugin version (4.5.5) differs from runtime version (4.9.3) intentionally

See comments in `gradle/libs.versions.toml` for details.

### Key Dependencies

- **Gradle**: 8.12
- **Kotlin**: 2.1.20
- **JVM**: 17
- **Kotest**: 5.9.1
- **Lucene**: 9.12.3 (official Apache release)
- **Flexmark**: 0.64.8 (markdown parsing)
