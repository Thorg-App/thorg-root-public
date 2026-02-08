package com.thorg.core.kernel.impl.internalApi

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.extensions.joinLines
import com.asgard.core.file.Directory
import com.asgard.core.file.impl.listDirectories
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlElement
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlMapper
import com.asgard.core.util.time.NowProvider
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.RecentVaultsProvider
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.core.vault.registration.RootMdValidationResult
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.core.vault.registration.VaultRegistrationValidator
import com.thorg.core.exception.VaultNotRegisteredException
import com.thorg.core.exception.VaultRootMdMalformedException
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.kernel.internalApi.VaultInternalAPI
import com.thorg.core.kernel.data.internalApi.vault.VaultRegistrationResult
import com.thorg.core.markdown.shallowParse.impl.TokenConstants
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent
import com.thorg.core.util.NoteIdGenerator
import com.thorg.core.visitHistory.VisitHistoryService

/**
 * Implementation of [VaultInternalAPI] that orchestrates vault registration and de-registration.
 *
 * Coordinates validation, root.md creation, and delegation to [VaultManager].
 */
class VaultInternalAPIImpl(
  private val vaultManager: VaultManager,
  private val validator: VaultRegistrationValidator,
  private val noteIdGenerator: NoteIdGenerator,
  private val nowProvider: NowProvider,
  private val yamlMapper: YamlMapper,
  private val recentVaultsProvider: RecentVaultsProvider,
  private val directoryWorkspace: DirectoryWorkspace,
  private val eventEmitter: EventEmitter,
  private val pathToNoteMap: PathToNoteMap,
  private val visitHistoryService: VisitHistoryService,
  outFactory: OutFactory,
) : VaultInternalAPI {
  private val out: Out = outFactory.getOutForClass(VaultInternalAPIImpl::class)

  override suspend fun register(directory: Directory): VaultRegistrationResult {
    out.info(
      "registering_vault",
      Val(directory, ValType.DIRECTORY),
    )

    val directoryCreated = ensureDirectoryExists(directory)

    val validationResult = validator.validate(directory)
    val rootMdCreated = when (validationResult) {
      is RootMdValidationResult.NoRootMd -> {
        createRootMd(directory)
        true
      }
      is RootMdValidationResult.ValidRootMd -> false
      is RootMdValidationResult.MalformedRootMd -> {
        throw VaultRootMdMalformedException(
          "root.md is malformed",
          missingField = validationResult.missingField,
          Val(directory, ValType.DIRECTORY),
          Val(validationResult.details, ValType.STRING_USER_AGNOSTIC),
        )
      }
    }

    val vault = vaultManager.addVault(directory)

    // Emit index events for all note candidate files in the newly registered vault
    val noteCandidates = vault.noteCandidateFiles()
    if (noteCandidates.isNotEmpty()) {
      eventEmitter.enqueueEventForEmission(
        noteCandidates.map { file ->
          IndexChangeRequestEvent(
            filePath = file.path,
            intent = IndexIntent.TO_INDEX,
            extraDebugInfo = "vault_registered",
          )
        },
      )
      out.debug("emitted_index_events_for_vault_registration") {
        listOf(
          Val(directory, ValType.DIRECTORY),
          Val(noteCandidates.size, ValType.COUNT),
        )
      }
    }

    out.info(
      "vault_registered",
      Val(directory, ValType.DIRECTORY),
      Val(rootMdCreated, ValType.BOOLEAN),
    )

    return VaultRegistrationResult(
      vault = vault,
      rootMdCreated = rootMdCreated,
    )
  }

  override suspend fun deregister(directory: Directory): Vault {
    out.info(
      "deregistering_vault",
      Val(directory, ValType.DIRECTORY),
    )

    // Drop any focused notes for this vault BEFORE de-indexing.
    // This prevents UNFOCUS errors when the note data is removed.
    visitHistoryService.dropFocusIfInVault(directory)

    // IMPORTANT: Retrieve notes BEFORE removing vault (need vault reference for filtering)
    val notesToDeindex = pathToNoteMap.getNotes().filter { note ->
      note.vault.directory.path.absoluteNormalizedPathStr == directory.path.absoluteNormalizedPathStr
    }

    val removedVault = vaultManager.removeVault(directory)
      ?: throw VaultNotRegisteredException(directory)

    // Emit de-index events for all notes that belonged to this vault
    if (notesToDeindex.isNotEmpty()) {
      eventEmitter.enqueueEventForEmission(
        notesToDeindex.map { note ->
          IndexChangeRequestEvent(
            filePath = note.filePath,
            intent = IndexIntent.TO_DEINDEX,
            extraDebugInfo = "vault_deregistered",
          )
        },
      )
      out.debug("emitted_deindex_events_for_vault_deregistration") {
        listOf(
          Val(directory, ValType.DIRECTORY),
          Val(notesToDeindex.size, ValType.COUNT),
        )
      }
    }

    out.info(
      "vault_deregistered",
      Val(directory, ValType.DIRECTORY),
    )

    return removedVault
  }

  /**
   * Ensures the directory exists, creating it if necessary.
   *
   * @return true if directory was created, false if it already existed
   */
  private suspend fun ensureDirectoryExists(directory: Directory): Boolean {
    if (directory.exists()) {
      return false
    }
    directory.mkdirs()
    out.info(
      "created_vault_directory",
      Val(directory, ValType.DIRECTORY),
    )
    return true
  }

  /**
   * Creates a minimal root.md file with required frontmatter fields.
   */
  private suspend fun createRootMd(directory: Directory) {
    val rootMdFile = directory.resolve("root.md")
    val currentMillis = nowProvider.currentMillis()
    val noteId = noteIdGenerator.generateUniqueNoteId()

    val frontMatterMap: Map<InternalYamlElement, InternalYamlElement> = mapOf(
      InternalYamlLiteral("id") to InternalYamlLiteral(noteId),
      InternalYamlLiteral("title") to InternalYamlLiteral("root"),
    )

    val frontMatterYaml = yamlMapper.toYamlString(InternalYamlMap(frontMatterMap))

    val rootMdContent = listOf(
      TokenConstants.FRONT_MATTER_SEPARATOR,
      frontMatterYaml,
      TokenConstants.FRONT_MATTER_SEPARATOR,
      "", // Empty markdown content
    ).joinLines()

    rootMdFile.writeText(rootMdContent)

    out.debug("created_root_md") {
      listOf(
        Val(rootMdFile.path.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
        Val(noteId, ValType.NOTE_ID),
      )
    }
  }

  override suspend fun getVaultsForDeregistration(): List<Vault> {
    val recentlyUsedVaults = recentVaultsProvider.getRecentlyUsedVaultsImperfectly()
    return recentlyUsedVaults.reversed()
  }

  override suspend fun getVaultsForRegistration(): List<Directory> {
    out.info("scanning_directories_for_registration")

    val childDirectories = directoryWorkspace
      .listDirectories()
      .filter { it.isHidden.not() }

    val registeredPaths = vaultManager.getVaults()
      .map { it.directory.path.absoluteNormalizedPathStr }
      .toSet()

    val eligibleDirectories = childDirectories
      .filter { it.path.absoluteNormalizedPathStr !in registeredPaths }
      .filter { validator.validate(it) is RootMdValidationResult.ValidRootMd }

    out.info(
      "found_eligible_directories_for_registration",
      Val(eligibleDirectories.size, ValType.COUNT),
    )

    return eligibleDirectories
  }
}
