package com.thorg.testsetup.linkIndex

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.testTools.extensionMethods.singleOrThrowWithMessage
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinks
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinks
import com.thorg.core.markdown.parse.data.Location
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase
import com.thorg.core.markdown.resolve.data.EvaluatedNoteLink
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.core.markdown.shallowParse.impl.MarkdownUtil
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.testsetup.PredictableTestNoteIdGenerator

data class ResolvedTestLink(
  val pointsToAnchorlessLowercase: PointsToAnchorlessLowercase,
  val from: LinkedTestNote,
  val to: MutableList<LinkedTestNote>,
  val location: Location,
  val type: ParsedNoteLink.Type,
)

data class UnresolvedTestLink(
  val pointsToAnchorlessLowercase: PointsToAnchorlessLowercase,
  val from: LinkedTestNote,
  val location: Location,
)

/** Represents test note that is used for testing note link relationships
 *
 * By relationships, here we mean the following:
 *  - [ResolvedNoteLink]
 *  - [UnresolvedNoteLink]
 *
 *  Assertions in this note are good for one time setup/assert tests. They
 *  are not good for testing when we modify the state of the workspace throughout
 *  the test.
 *  */
class LinkedTestNote(
  val id: NoteId,
  val file: File,
  val workspaceDir: DirectoryWorkspace,
  val vaultDir: Directory,
  val noteName: String,
  val fileChangesEventEmitter: ManualFileChangesEventEmitter?,
  val vaultName: String,
) {
  /**
   * We want to be able to combine the targets for links that have multiple direct targets.
   * ([Use case: Same Name Target Note in 2nd Vault ("Tyozka" Problem)](thorg://notes/ac7mcukuffqwhrj45xaf8xi))
   *
   * To do this just having [PointsToAnchorlessLowercase] is not enough as that does
   * not account for multiple links from the same note. Hence, we need [PointsToAnchorlessLowercase]
   * combined with its location in the file.
   * */
  val expectedResolvedOutgoing: MutableMap<Location, ResolvedTestLink> = mutableMapOf()
  val expectedUnresolvedOutgoing: MutableMap<Location, UnresolvedTestLink> = mutableMapOf()
  val expectedIncoming: MutableSet<ResolvedTestLink> = mutableSetOf()

  /** Be careful not to accidentally add an actual note that resolves this link. */
  suspend fun addUnresolvedVaultLessLink(
    unresolvedTargetNoteName: String,
    type: ParsedNoteLink.Type,
  ): LinkedTestNote = addUnresolved(unresolvedTargetNoteName, type, null)

  suspend fun addUnresolvedFullyQualifiedLink(
    unresolvedTargetNoteName: String,
    type: ParsedNoteLink.Type,
    vaultName: String,
  ): LinkedTestNote = addUnresolved(unresolvedTargetNoteName, type, vaultName)

  private suspend fun LinkedTestNote.addUnresolved(
    unresolvedTargetNoteName: String,
    type: ParsedNoteLink.Type,
    vaultNameForFullyQualified: String?,
  ): LinkedTestNote {
    val pair =
      addLinkWithoutModifyingExpectedData(
        unresolvedTargetNoteName,
        type,
        vaultNameForFullyQualified,
      )

    // Record link relationship for later testing.
    val link =
      UnresolvedTestLink(
        pointsToAnchorlessLowercase = pair.pointsTo,
        from = this,
        location = pair.location,
      )

    expectedUnresolvedOutgoing.put(pair.location, link)

    return this
  }

  suspend fun setMarkdownContentRaw(markdownContent: String) {
    file.writeText(
      MarkdownUtil.rejoin(
        MarkdownUtil.split(file).frontmatterRaw,
        markdownContent,
      ),
    )

    fileChangesEventEmitter!!.emitFilesModified(listOf(file.path))
  }

  suspend fun addResolvedVaultLessLinkTo(
    otherNote: LinkedTestNote,
    typeOfLink: ParsedNoteLink.Type,
  ) {
    addResolvedLink(otherNote, typeOfLink, null)
  }

  suspend fun addResolvedFullQualifiedLinkTo(
    otherNote: LinkedTestNote,
    typeOfLink: ParsedNoteLink.Type,
  ) {
    addResolvedLink(otherNote, typeOfLink, otherNote.vaultDir.name)
  }

  private suspend fun LinkedTestNote.addResolvedLink(
    otherNote: LinkedTestNote,
    typeOfLink: ParsedNoteLink.Type,
    vaultNameForFullyQualified: String?,
  ) {
    val location =
      addLinkWithoutModifyingExpectedData(
        otherNote.noteName,
        typeOfLink,
        vaultNameForFullyQualified,
      ).location

    recordRelationshipInExpectedDataWithoutModifyingMarkdown(location, otherNote, typeOfLink)
  }

  suspend fun addLinkWithoutModifyingExpectedDataGetTestNoteBack(
    noteName: String,
    typeOfLink: ParsedNoteLink.Type,
    vaultNameForFullyQualified: String? = null,
    appendType: AppendType = AppendType.SPACE,
  ): LinkedTestNote {
    addLinkWithoutModifyingExpectedData(
      noteName,
      typeOfLink,
      vaultNameForFullyQualified,
      appendType,
    )

    return this
  }

  suspend fun addLinkWithoutModifyingExpectedData(
    noteName: String,
    typeOfLink: ParsedNoteLink.Type,
    vaultNameForFullyQualified: String? = null,
    appendType: AppendType = AppendType.SPACE,
  ): LocationAndPointsTo {
    // Add actual link
    file.appendText(appendType.delimiter, asNewLine = false)

    val vaultPrefix =
      if (vaultNameForFullyQualified == null) {
        ""
      } else {
        "$vaultNameForFullyQualified/"
      }

    val locationAndPointsTo: LocationAndPointsTo =
      if (typeOfLink == ParsedNoteLink.Type.TAG) {
        require(noteName.startsWith("tags."))
        require(vaultNameForFullyQualified == null) {
          "Tags cannot be prefixed with vault name."
        }

        LocationAndPointsTo(
          appendToFileGetLocation("${typeOfLink.prefix}${noteName.substring("tags.".length)}"),
          PointsToAnchorlessLowercase(noteName.lowercase()),
        )
      } else {
        val vaultQualifiedName = "$vaultPrefix$noteName"

        LocationAndPointsTo(
          appendToFileGetLocation("${typeOfLink.prefix}$vaultQualifiedName${typeOfLink.suffix}"),
          PointsToAnchorlessLowercase(vaultQualifiedName.lowercase()),
        )
      }

    file.appendText(appendType.delimiter, asNewLine = false)

    return locationAndPointsTo
  }

  private suspend fun appendToFileGetLocation(linkText: String): Location {
    val frontMatterLength =
      (MarkdownUtil.split(file).frontmatterRaw + "---\n" + "---\n").length

    val startOffsetInclusive = file.length().toInt() - frontMatterLength
    file.appendText(linkText, asNewLine = false)
    val endOffsetExclusive = file.length().toInt() - frontMatterLength
    val location =
      Location(
        startOffsetInclusive,
        endOffsetExclusive,
      )

    this.fileChangesEventEmitter?.emitFilesModified(listOf(file.path))

    return location
  }

  fun recordRelationshipInExpectedDataWithoutModifyingMarkdown(
    location: Location,
    otherNote: LinkedTestNote,
    type: ParsedNoteLink.Type,
  ) {
    // Record link relationship for later testing.
    val pointsToAnchorless = PointsToAnchorlessLowercase(otherNote.noteName.lowercase())

    val preExistingLink = expectedResolvedOutgoing[location]
    if (preExistingLink == null) {
      val link =
        ResolvedTestLink(
          location = location,
          pointsToAnchorlessLowercase = pointsToAnchorless,
          from = this,
          to = mutableListOf(otherNote),
          type = type,
        )
      expectedResolvedOutgoing[location] = link
    } else {
      preExistingLink.to.add(otherNote)
    }

    val link = expectedResolvedOutgoing[location]!!

    otherNote.expectedIncoming.add(link)
  }

  suspend fun assertLinksMatchWhatWasExpected(actualNote: Note) {
    assertOutgoingLinks(actualNote.outgoingLinks())

    assertIncomingBacklinks(actualNote.incomingBacklinks())
  }

  private fun assertIncomingBacklinks(incomingBacklinks: IncomingBacklinks) {
    val actualIncoming = incomingBacklinks.links

    if (actualIncoming.size != expectedIncoming.size) {
      throw AssertionError(
        "Expected [${expectedIncoming.size}] incoming backlinks, but found [${actualIncoming.size}]",
      )
    }

    actualIncoming.forEach { actualLink ->
      val expectedIncoming =
        expectedIncoming.singleOrThrowWithMessage(
          { expected ->
            expected.from.id == actualLink.originId &&
              expected.location == actualLink.location
          },
          {
            "Expected to find incoming link for [${actualLink.pointsToAnchorlessLowercase}]/from [${actualLink.originId}] to come into the note [${this.noteName}]/id=[${this.id}]\n" +
              "\n" +
              "Origin Note ID: ${actualLink.originId}:\n" +
              "--------------------------------------------------------------------------------\n" +
              "Destination Note content (${this.file}):\n" +
              "--------------------------------------------------------------------------------\n" +
              "${this.file.readText()}\n" +
              "--------------------------------------------------------------------------------\n" +
              "Actual Incoming Links (count=${actualIncoming.size}):\n" +
              "--------------------------------------------------------------------------------\n" +
              actualIncoming.joinToString("\n") + "\n" +
              "--------------------------------------------------------------------------------\n"
          },
        )

      if (expectedIncoming.from.id != actualLink.originId) {
        throwAssertionError(
          "Expected incoming link from note=[${expectedIncoming.from.noteName}]/id=[${expectedIncoming.from.id}] but found from id=[${actualLink.originId}]",
        )
      }
    }
  }

  private suspend fun assertOutgoingLinks(outgoingLinks: OutgoingLinks) {
    assertUnresolved(outgoingLinks.unresolved)

    assertResolved(outgoingLinks.resolved)
  }

  private fun assertUnresolved(unresolved: List<EvaluatedNoteLink>) {
    if (unresolved.size != expectedUnresolvedOutgoing.size) {
      throwAssertionError(
        "Expected ${expectedUnresolvedOutgoing.size} unresolved outgoing links, but found ${unresolved.size}",
      )
    }

    unresolved.forEach { actualUnresolved ->
      val expectedUnresolved =
        expectedUnresolvedOutgoing[actualUnresolved.location]

      if (expectedUnresolved == null) {
        throwAssertionError(
          "Did not find \n[${actualUnresolved.location}] in expectedUnresolvedOutgoing, " +
            "the existing expected keys are \n[${expectedUnresolvedOutgoing.keys}],\n" +
            " While looking for [${actualUnresolved.pointsToAnchorlessLowercase}].\n\n",
        )
      }

      if (expectedUnresolved!!.from.id != this.id) {
        throwAssertionError(
          "Expected unresolved link from note=[${this.noteName}]/id=[${this.id}] but found from=[${expectedUnresolved.from.noteName}]/id=[${expectedUnresolved.from.id}]",
        )
      }

      if (expectedUnresolved!!.pointsToAnchorlessLowercase != actualUnresolved.pointsToAnchorlessLowercase) {
        throwAssertionError(
          "Expected unresolved link from note=[${this.noteName}]/id=[${this.id}] to point to [${expectedUnresolved.pointsToAnchorlessLowercase}] but found [${actualUnresolved.pointsToAnchorlessLowercase}]",
        )
      }
    }
  }

  private fun fileContentsString(): String =
    "File contents:\n" +
      "---------------------------------------------------------------------------------\n" +
      file.readText() +
      "\n---------------------------------------------------------------------------------\n"

  private suspend fun assertResolved(actualResolvedList: List<ResolvedNoteLink>) {
    if (actualResolvedList.size != expectedResolvedOutgoing.size) {
      throwAssertionError(
        "Expected [${expectedResolvedOutgoing.size}] outgoing links, but found [${actualResolvedList.size}]\n" +
          "Actual RESOLVED outgoing links:\n" +
          "---------------------------------------------------------------------------------\n" +
          actualResolvedList.joinToString("\n") +
          "\n---------------------------------------------------------------------------------\n" +
          "Expected RESOLVED outgoing links:\n" +
          "---------------------------------------------------------------------------------\n" +
          expectedResolvedOutgoing.values.joinToString("\n") +
          "\n---------------------------------------------------------------------------------\n",
      )
    }
    actualResolvedList.forEach { actualResolved ->
      val expectedResolved = expectedResolvedOutgoing[actualResolved.location]

      if (expectedResolved == null) {
        throwAssertionError(
          "Did not find \n[${actualResolved.location}] in expectedResolvedOutgoing, the existing expected keys are \n[${expectedResolvedOutgoing.keys}],\n When looking for [${actualResolved.pointsToAnchorlessLowercase}].\n\n",
        )
      }

      val expectedTargetsIds = expectedResolved!!.to.map { it.id }.toSet()
      val actualTargetsIds = actualResolved.directTargets.ids()

      if (expectedTargetsIds != actualTargetsIds) {
        throwAssertionError(
          "Expected links from note=[${this.noteName}]/id=[${this.id}] to contain target with matching ids. Expected IDs size=[${expectedTargetsIds.size}] actualToIdsSize=[${actualTargetsIds.size}]. Expected Target IDs=[$expectedTargetsIds] Actual Target IDs=[$actualTargetsIds]",
        )
      }
    }
  }

  fun throwAssertionError(message: String): Unit = throw AssertionError(message + "\n" + fileContentsString())

  override fun toString(): String = "LinkedTestNote(note=[${vaultDir.name}/$noteName] id=[$id])"

  suspend fun appendLine(textToAppend: String) {
    file.appendText(textToAppend, asNewLine = true)

    fileChangesEventEmitter?.emitFilesModified(listOf(file.path))
  }

  companion object {
    suspend fun newNote(
      workspaceDir: Directory,
      vaultName: String,
      noteName: String,
      shouldCreateVaultDir: Boolean = false,
      fileChangesEventEmitter: ManualFileChangesEventEmitter? = null,
      initialMarkdownContent: String = "",
    ): LinkedTestNote {
      workspaceDir.verifyExists()

      val vaultDir = workspaceDir.resolveDirectory(vaultName)
      if (shouldCreateVaultDir) {
        vaultDir.mkdirs()
      } else {
        vaultDir.verifyExists()
      }

      val id = PredictableTestNoteIdGenerator.getNoteId(vaultName)
      val file = vaultDir.resolve("$noteName.md")
      file.writeText(basicFrontmatter(id, noteName))
      if (initialMarkdownContent.isNotEmpty()) {
        file.appendText(initialMarkdownContent, asNewLine = true)
      }

      fileChangesEventEmitter?.emitFilesCreated(listOf(file.path))

      return LinkedTestNote(
        id = id,
        file = file,
        workspaceDir = DirectoryWorkspace.standard(workspaceDir),
        vaultDir = vaultDir,
        vaultName = vaultName,
        noteName = noteName,
        fileChangesEventEmitter = fileChangesEventEmitter,
      )
    }

    private fun basicFrontmatter(
      id: String,
      noteName: String,
    ): String =
      """---
id: $id
title: "$noteName"
desc: ''
updated: 222
---
"""
  }
}

enum class AppendType(
  val delimiter: String,
) {
  NEWLINE("\n"),
  SPACE(" "),
}

data class LocationAndPointsTo(
  val location: Location,
  val pointsTo: PointsToAnchorlessLowercase,
)
