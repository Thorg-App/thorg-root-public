# Recently Used Vault Provider - Private Implementation Notes

## Technical Details

### Query Implementation
The `recentlyUsedNotes` query uses:
- `MatchAllDocsQuery()` - matches all documents
- `Sort(SortField(VISITED_MILLIS.fieldName, SortField.Type.LONG, true))` - sorts descending by visit time
- `shouldKeepZeroScoreDocs = true` - keeps all results since we're filtering by sort not score

This follows the same pattern as empty search queries that sort by visited date.

### InternalSearchObjects Modification
Had to change from `data class` to regular `class` with `lateinit var` for the provider because:
1. `InternalSearchObjects` is created early in `ThorgKernelBuilder.build()`
2. `searchIndex` is created later in `Initializer`
3. `RecentlyUsedVaultsProvider` depends on both `searchIndex` and `vaultGetter`

Alternative approaches considered:
- Making provider nullable - rejected because it would complicate API usage
- Passing a factory function - rejected as over-engineering for this simple case
- Creating provider with stubs - rejected because stubs don't match real behavior

### VaultGetter Adapter
In `Initializer.kt`, used an anonymous object to adapt workspace.vaults:
```kotlin
vaultGetter = object : VaultGetter {
  override suspend fun getVaults() = workspace.vaults
}
```

This was necessary because `workspace.vaults` is a `List<Vault>` property, not a `VaultGetter`, and `vaultProviderL1` is private in `ThorgKernelImpl`.

## Potential Future Improvements
1. **Caching**: The recent notes query runs every time `getRecentlyUsedVaultsImperfectly()` is called. Could add caching with invalidation.
2. **Configurable limit**: The 150 note limit is hardcoded. Could make it configurable.
3. **Perfect ordering**: Current implementation is "imperfect" - could be made perfect by tracking vault usage separately.
4. **Performance**: If performance becomes an issue, could maintain a separate index just for vault recency.

## Testing Notes
- Unit tests use mockk for mocking SearchIndex and VaultGetter
- Integration tests depend on test data commit THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1
- Integration tests assume notes have visit history populated in the test data

## Known Limitations
1. **"Imperfect" ordering**: Only considers last 150 notes. If a user has more vaults than are represented in those 150 notes, some vault ordering will fall back to alphabetical.
2. **No caching**: Every call queries the index. Fine for infrequent operations but could be optimized if called frequently.
3. **Depends on visit history**: If visit history is not populated, all vaults will be ordered alphabetically.
