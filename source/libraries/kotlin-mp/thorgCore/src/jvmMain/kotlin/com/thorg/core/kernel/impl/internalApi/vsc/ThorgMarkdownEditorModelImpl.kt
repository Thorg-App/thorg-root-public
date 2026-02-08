package com.thorg.core.kernel.impl.internalApi.vsc

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.SecurityAddOn
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.DeserializationException
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlMapSerializer
import com.asgard.core.serialization.yaml.yamlMapper
import com.google.common.hash.Hashing
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.kernel.config.MarkdownEditorConfig
import com.thorg.core.kernel.data.internalApi.vsc.MarkdownEditorChangeResult
import com.thorg.core.kernel.internalApi.vsc.DocumentHash
import com.thorg.core.kernel.internalApi.vsc.MarkdownChangeOrigin
import com.thorg.core.kernel.internalApi.vsc.MarkdownEchoCache
import com.thorg.core.kernel.internalApi.vsc.ThorgMarkdownEditorModel
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.markdown.shallowParse.impl.MarkdownUtil
import com.thorg.core.markdown.shallowParse.impl.ParsedNativeDocument
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.MarkdownContentChangedEvent
import com.thorg.core.orchestration.events.data.NativeEditorFrontmatterIssueEvent
import com.thorg.core.shared.sse.NativeEditorFrontmatterIssueType
import com.thorg.core.shared.vsc.MarkdownNativeEditorChangeApiRequest
import com.thorg.core.shared.vsc.MarkdownThorgWYSIWYGEditorChangeApiRequest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * [ThorgMarkdownEditorModel](thorg://notes/l40oygomq3vhfe2vdr5l2aas9)
 *
 * Implementation of [ThorgMarkdownEditorModel].
 *
 * Handles markdown synchronization between VSCode native editor and WYSIWYG webview.
 * Uses a shared echo cache for BOTH directions to prevent infinite update loops.
 *
 * Exposed through controller API: ref.anchor_point.NYpwnS0AVUhIgjnqk2U3lGv0.E
 */
@AnchorPoint("anchor_point.w74s9keuk4Cs2VnixfjVCizA.E")
class ThorgMarkdownEditorModelImpl(
  private val echoCache: MarkdownEchoCache,
  private val vaultRegistry: VaultRegistry,
  private val eventEmitter: EventEmitter,
  private val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
  outFactory: OutFactory,
  private val config: MarkdownEditorConfig = MarkdownEditorConfig(),
) : ThorgMarkdownEditorModel {

  private val out: Out = outFactory.getOutForClass(ThorgMarkdownEditorModelImpl::class)
  private val frontMatterProcessor = FrontMatterProcessor(yamlMapper())
  private val yamlMapper = yamlMapper()

  override suspend fun handleChangeFromNative(
    request: MarkdownNativeEditorChangeApiRequest,
    origin: MarkdownChangeOrigin,
  ): MarkdownEditorChangeResult {
    // Parse and validate native document (handles frontmatter extraction and validation)
    return when (val parseResult = parseNativeDocument(request.fullDocument, request.filePath)) {
      is NativeDocumentParseResult.Success -> {
        handleChangeInternal(
          filePath = request.filePath,
          markdown = parseResult.markdown,
          frontmatterJson = parseResult.frontmatterJson,
          receivedFrom = origin,
        )
      }
      is NativeDocumentParseResult.FrontmatterNotPresent -> {
        emitFrontmatterIssueEvent(
          filePath = request.filePath,
          issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_NOT_PRESENT,
          reason = null,
        )
        MarkdownEditorChangeResult.FrontmatterNotPresent
      }
      is NativeDocumentParseResult.FrontmatterMissingId -> {
        emitFrontmatterIssueEvent(
          filePath = request.filePath,
          issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_MISSING_ID,
          reason = null,
        )
        MarkdownEditorChangeResult.FrontmatterMissingId
      }
      is NativeDocumentParseResult.Malformed -> {
        emitFrontmatterIssueEvent(
          filePath = request.filePath,
          issueType = NativeEditorFrontmatterIssueType.FRONTMATTER_MALFORMED,
          reason = parseResult.reason,
        )
        MarkdownEditorChangeResult.Malformed(parseResult.reason)
      }
    }
  }

  /**
   * Parses a native editor document, extracting and validating frontmatter.
   *
   * Performs three validations:
   * 1. Document has frontmatter (not markdown-only)
   * 2. Frontmatter is valid YAML
   * 3. Frontmatter contains non-blank 'id' field
   *
   * @param fullDocument The complete document content including frontmatter and markdown
   * @param filePath Path to the file (used for logging on parse errors)
   * @return Parse result indicating success with extracted content, or specific failure reason
   */
  private suspend fun parseNativeDocument(
    fullDocument: String,
    filePath: String,
  ): NativeDocumentParseResult {
    // Step 1: Split document into frontmatter and markdown
    val parsedDocument = MarkdownUtil.trySplit(fullDocument)

    return when (parsedDocument) {
      is ParsedNativeDocument.MarkdownOnly -> {
        NativeDocumentParseResult.FrontmatterNotPresent
      }
      is ParsedNativeDocument.WithFrontmatter -> {
        // Step 2: Convert YAML frontmatter to JSON
        when (val yamlToJsonResult = tryConvertYamlToJson(parsedDocument.frontmatterRaw, filePath)) {
          is YamlToJsonResult.Malformed -> {
            NativeDocumentParseResult.Malformed(yamlToJsonResult.reason)
          }
          is YamlToJsonResult.Success -> {
            // Step 3: Validate that frontmatter contains non-blank 'id' field
            if (validateFrontmatterHasId(yamlToJsonResult.json) != null) {
              NativeDocumentParseResult.FrontmatterMissingId
            } else {
              NativeDocumentParseResult.Success(
                markdown = parsedDocument.markdownRaw,
                frontmatterJson = yamlToJsonResult.json,
              )
            }
          }
        }
      }
    }
  }

  /**
   * Result of parsing a native editor document.
   *
   * Contains all possible outcomes from [parseNativeDocument]:
   * - [Success]: Document was parsed and validated successfully
   * - [FrontmatterNotPresent]: Document has no frontmatter block
   * - [FrontmatterMissingId]: Frontmatter exists but lacks required 'id' field
   * - [Malformed]: Frontmatter YAML could not be parsed
   */
  private sealed class NativeDocumentParseResult {
    /** Successfully parsed document with extracted content. */
    data class Success(
      val markdown: String,
      val frontmatterJson: String,
    ) : NativeDocumentParseResult()

    /** Document is markdown-only without frontmatter. */
    data object FrontmatterNotPresent : NativeDocumentParseResult()

    /** Frontmatter exists but is missing required 'id' field. */
    data object FrontmatterMissingId : NativeDocumentParseResult()

    /** Frontmatter YAML is malformed and could not be parsed. */
    data class Malformed(val reason: String) : NativeDocumentParseResult()
  }

  override suspend fun handleChangeFromWebview(
    request: MarkdownThorgWYSIWYGEditorChangeApiRequest,
    origin: MarkdownChangeOrigin,
  ): MarkdownEditorChangeResult {
    // WYSIWYG sends pre-parsed content - no parsing needed, no MALFORMED possible
    return handleChangeInternal(
      filePath = request.filePath,
      markdown = request.markdown,
      frontmatterJson = request.frontmatterJson,
      receivedFrom = origin,
    )
  }

  /**
   * Attempts to convert YAML frontmatter to JSON string.
   *
   * @return [YamlToJsonResult.Success] with JSON string, or [YamlToJsonResult.Malformed] with error message.
   */
  private suspend fun tryConvertYamlToJson(
    frontmatterYaml: String,
    filePath: String,
  ): YamlToJsonResult {
    return try {
      val yamlMap = yamlMapper.fromYamlString(frontmatterYaml)
      val json = Json.encodeToString(InternalYamlMapSerializer, yamlMap)
      YamlToJsonResult.Success(json)
    } catch (e: DeserializationException) {
      out.warn(
        "Malformed YAML frontmatter in native editor change",
        Val(filePath, ValType.FILE_PATH_STRING),
        Val(e),
      )
      YamlToJsonResult.Malformed("Invalid YAML frontmatter: ${e.message ?: "parsing error"}")
    } catch (e: Exception) {
      out.warn(
        "Unexpected error parsing YAML frontmatter",
        Val(filePath, ValType.FILE_PATH_STRING),
        Val(e),
      )
      YamlToJsonResult.Malformed("Failed to parse frontmatter: ${e.message ?: "unknown error"}")
    }
  }

  /** Result of attempting to convert YAML to JSON. */
  private sealed class YamlToJsonResult {
    data class Success(val json: String) : YamlToJsonResult()
    data class Malformed(val reason: String) : YamlToJsonResult()
  }

  /**
   * Validates that frontmatter JSON contains a non-blank 'id' field.
   *
   * @return [MarkdownEditorChangeResult.FrontmatterMissingId] if validation fails, null if valid.
   */
  private fun validateFrontmatterHasId(frontmatterJson: String): MarkdownEditorChangeResult.FrontmatterMissingId? {
    val frontmatterMap = try {
      Json.parseToJsonElement(frontmatterJson)
    } catch (e: Exception) {
      // If JSON parsing fails, treat as missing id (should not happen since we just created this JSON)
      return MarkdownEditorChangeResult.FrontmatterMissingId
    }

    if (frontmatterMap !is JsonObject) {
      return MarkdownEditorChangeResult.FrontmatterMissingId
    }

    val idValue = frontmatterMap["id"]
    if (idValue == null || idValue is JsonNull) {
      return MarkdownEditorChangeResult.FrontmatterMissingId
    }

    // Check for blank value (empty string or whitespace-only)
    if (idValue is JsonPrimitive) {
      val content = idValue.content
      if (content.isBlank()) {
        return MarkdownEditorChangeResult.FrontmatterMissingId
      }
    }

    return null
  }

  /**
   * Shared logic for processing markdown changes from either editor type.
   *
   * @param filePath Absolute path to the markdown file.
   * @param markdown Markdown content without frontmatter.
   * @param frontmatterJson Frontmatter as JSON string, or null if no frontmatter.
   * @param receivedFrom The editor origin.
   */
  private suspend fun handleChangeInternal(
    filePath: String,
    markdown: String,
    frontmatterJson: String?,
    receivedFrom: MarkdownChangeOrigin,
  ): MarkdownEditorChangeResult {
    // Step 1: Validate path is within a registered vault
    val validationResult = validatePathWithinVault(filePath)
    if (validationResult != null) {
      return validationResult
    }

    // Step 2: Compute content hash for echo detection
    val contentHash = computeContentHash(markdown, frontmatterJson)

    // Step 3: Check if this is an echo (we recently sent this TO the editor that's now sending to us)
    if (echoCache.isIncomingEchoConsumesIfItIs(filePath, contentHash, receivedFrom)) {
      out.debug("Dropping change as echo") {
        listOf(
          Val(filePath, ValType.FILE_PATH_STRING),
          Val(receivedFrom.name, ValType.STRING_USER_AGNOSTIC, "receivedFrom"),
        )
      }
      return MarkdownEditorChangeResult.DroppedAsEcho
    }

    // Step 4: Write to file (ONLY for webview changes)
    // CRITICAL: We MUST NOT write to file when change came from NativeEditor.
    // VSCode's native text editor already writes to disk. If we also wrote,
    // we'd have two concurrent writers to the same file - a recipe for data corruption.
    // The webview editor does NOT write to disk, so we must handle that here.
    //
    //
    // Alternative: Right now we SIMPLIFY and write to file on the server side.
    // A more complex but potentially better approach (better in terms of fewer
    // chances of data issues) is sending the updates for the mark-down that has
    // happened to the native editor, instead of writing them on the server.
    // That way we would truly have a single writer. During testing VSCode has
    // handling writes from some other process to the file it has opened really well
    // as being able to support UNDO operations for the data that came from outside it.
    // Hence, for now we go with simpler route but this is something to consider. #nk
    if (receivedFrom == MarkdownChangeOrigin.WebviewEditor) {
      writeContentToFile(filePath, markdown, frontmatterJson)
    }

    // Step 5: Determine the target editor (opposite of where we received from)
    val sendTo = receivedFrom.opposite()

    // Step 6: Record that we're sending this TO the other editor (to detect future echoes)
    echoCache.recordOutgoing(filePath, contentHash, sendTo)

    // Step 7: Conditionally emit event for SSE broadcast to the other editor
    if (shouldEmitEvent(receivedFrom)) {
      eventEmitter.enqueueEventForEmission(
        MarkdownContentChangedEvent(
          filePath = filePath,
          markdown = markdown,
          frontmatterJson = frontmatterJson,
          origin = receivedFrom,
        )
      )
    } else {
      out.debug("Skipping event emission for WebviewEditor origin (config disabled)") {
        listOf(Val(filePath, ValType.FILE_PATH_STRING))
      }
    }

    out.debug("Processed markdown change") {
      listOf(
        Val(filePath, ValType.FILE_PATH_STRING),
        Val(receivedFrom.name, ValType.STRING_USER_AGNOSTIC, "receivedFrom"),
        Val(sendTo.name, ValType.STRING_USER_AGNOSTIC, "sendTo"),
      )
    }

    return MarkdownEditorChangeResult.Processed
  }

  /**
   * Validates that the file path is within a registered vault.
   *
   * Uses canonical path resolution to prevent symlink escape attacks.
   *
   * @return null if valid, or a ValidationError result if invalid
   */
  @SecurityAddOn("We shouldn't be writing markdown files outside of our vaults")
  private suspend fun validatePathWithinVault(filePathStr: String): MarkdownEditorChangeResult.ValidationError? {
    val filePathObj: FilePath
    try {
      filePathObj = filePath(filePathStr)
    } catch (e: Exception) {
      return MarkdownEditorChangeResult.ValidationError(
        "Invalid file path: [$filePathStr]"
      )
    }

    val canonicalFilePath = filePathObj.canonical
    val vaults = vaultRegistry.getAll()

    for (vault in vaults) {
      val vaultCanonicalPath = vault.directory.path.canonical
      if (canonicalFilePath.startsWith(vaultCanonicalPath)) {
        // File is within this vault - validation passed
        return null
      }
    }

    out.warn(
      "Path outside registered vaults",
      Val(filePathStr, ValType.FILE_PATH_STRING),
      Val(canonicalFilePath, ValType.FILE_PATH_STRING, "canonical"),
    )

    return MarkdownEditorChangeResult.ValidationError(
      "File path is not within any registered vault: [$filePathStr]"
    )
  }

  /**
   * Computes Murmur3-128 hash of content for echo detection.
   *
   * Uses Guava's battle-tested implementation. Murmur3-128 is used because:
   * - Fast (important for frequent editor changes)
   * - 128-bit output provides negligible collision probability
   * - No cryptographic requirements (echo detection only)
   * - Thread-safe (Guava's HashFunction is immutable)
   */
  private fun computeContentHash(markdown: String, frontmatterJson: String?): DocumentHash {
    val combined = if (frontmatterJson != null) {
      "$markdown|$frontmatterJson"
    } else {
      markdown
    }
    return DocumentHash(MURMUR3_128.hashString(combined, Charsets.UTF_8).toString())
  }

  /**
   * Determines whether an event should be emitted based on origin and config.
   *
   * Events from NativeEditor are always emitted (to update webview).
   * Events from WebviewEditor are only emitted if [MarkdownEditorConfig.emitEventsFromWebviewToNative] is true.
   */
  private fun shouldEmitEvent(origin: MarkdownChangeOrigin): Boolean {
    return when (origin) {
      MarkdownChangeOrigin.NativeEditor -> true
      MarkdownChangeOrigin.WebviewEditor -> config.emitEventsFromWebviewToNative
    }
  }

  /**
   * Emits an event to notify the WYSIWYG webview of a frontmatter issue.
   *
   * This allows the webview to react by blocking edits and displaying a call-to-action.
   */
  private suspend fun emitFrontmatterIssueEvent(
    filePath: String,
    issueType: NativeEditorFrontmatterIssueType,
    reason: String?,
  ) {
    eventEmitter.enqueueEventForEmission(
      NativeEditorFrontmatterIssueEvent(
        filePath = filePath,
        issueType = issueType,
        reason = reason,
      )
    )
    out.debug("Emitted frontmatter issue event") {
      listOf(
        Val(filePath, ValType.FILE_PATH_STRING),
        Val(issueType.name, ValType.STRING_USER_AGNOSTIC, "issueType"),
      )
    }
  }

  private companion object {
    /** Guava's Murmur3-128 hasher - immutable and thread-safe. */
    private val MURMUR3_128 = Hashing.murmur3_128()
  }

  /**
   * Writes combined frontmatter + markdown content to file.
   *
   * IMPORTANT: This should ONLY be called for changes from [MarkdownChangeOrigin.WebviewEditor].
   * The webview editor does not write to disk itself, so the server must persist changes.
   *
   * For [MarkdownChangeOrigin.NativeEditor], VSCode's native text editor already writes to disk.
   * Calling this for native editor changes would create TWO concurrent writers to the same file,
   * which can cause data corruption and lost edits. The native editor is the authority for its writes.
   *
   * After writing, triggers re-indexing via [ManualFileChangesEventEmitter]
   * to ensure the kernel's note index stays in sync.
   */
  private suspend fun writeContentToFile(
    filePathStr: String,
    markdown: String,
    frontmatterJson: String?,
  ) {
    val filePathObj: FilePath = filePath(filePathStr)
    val file: File = filePathObj.toFile()

    val fullContent = if (frontmatterJson != null) {
      // Parse JSON frontmatter to YAML map and rejoin
      val frontmatter = FrontMatter.parseFromJson(frontmatterJson)
      frontMatterProcessor.rejoin(frontmatter.data, markdown)
    } else {
      // No frontmatter, just write markdown
      markdown
    }

    file.writeText(fullContent)

    // Trigger re-indexing to keep kernel's note index in sync
    manualFileChangesEventEmitter.emitFilesModified(listOf(filePathObj))
  }
}
