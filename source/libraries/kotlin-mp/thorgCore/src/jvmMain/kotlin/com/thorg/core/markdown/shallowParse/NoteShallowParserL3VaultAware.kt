package com.thorg.core.markdown.shallowParse

import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.thorg.core.data.InternalByPathFindObjects
import com.thorg.core.data.core.Vault
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry
import com.thorg.core.markdown.shallowParse.data.FileAndMetadata
import com.thorg.core.markdown.shallowParse.data.ShallowParsedResult
import com.thorg.core.markdown.shallowParse.impl.VaultFinder

/**
 * On top of [[NoteShallowParserL2]] that is vault aware,
 * able to assign vaults to the files.  */
interface NoteShallowParserL3VaultAware {
  /**
   * Shallow parses staged entries that are expected to exist.
   *
   * Note: The original order of entries is NOT preserved in the result.
   */
  suspend fun shallowParseForEntriesUnordered(
    expectToExistEntries: List<StagedEntry>,
  ): List<ShallowParsedResult<StagedEntry>>
}

class NoteShallowParserL3VaultAwareImpl(
  private val outFactory: OutFactory,
  private val noteShallowParserL2: NoteShallowParserL2,
  internalByPathFindObjects: InternalByPathFindObjects,
) : NoteShallowParserL3VaultAware {
  val vaultFinder: VaultFinder = internalByPathFindObjects.vaultFinder

  private val out = outFactory.getOutForClass(NoteShallowParserL3VaultAwareImpl::class)

  override suspend fun shallowParseForEntriesUnordered(
    expectToExistEntries: List<StagedEntry>,
  ): List<ShallowParsedResult<StagedEntry>> {
    // Pre-compute vault for each entry (suspend calls must happen outside groupBy lambda)
    val entryToVault: Map<StagedEntry, Vault> =
      expectToExistEntries.associateWith { vaultFinder.find(it.filePath) }

    return expectToExistEntries
      // Group by pre-computed vault.
      .groupBy { entryToVault.getValue(it) }
      .entries
      // Parse each group of files.
      .map {
        val vault = it.key
        val entriesForVault = it.value

        val filesAndMetadata =
          entriesForVault.map { entry ->
            FileAndMetadata(file(entry.filePath), entry)
          }
        noteShallowParserL2.shallowParseWithPassthrough(
          vault,
          filesAndMetadata,
        )
      }.flatten()
  }
}
