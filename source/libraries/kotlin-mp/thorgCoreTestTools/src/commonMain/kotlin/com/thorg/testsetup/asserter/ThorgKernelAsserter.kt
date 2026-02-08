package com.thorg.testsetup.asserter

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.testTools.tmpTestDir
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.data.extensions.containsNoteWithNameNoCase
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.graph.traverserL1.data.DescendentsRequest
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.kernel.lookup
import com.thorg.core.kernel.search
import com.thorg.core.testExtensions.shouldHaveNoteNames
import com.thorg.testsetup.data.SearchTestNote
import com.thorg.testsetup.data.id
import com.thorg.testsetup.data.reverseID
import com.thorg.testsetup.extensions.shouldHaveNoteNames
import com.thorg.testsetup.extensions.shouldHaveSize
import com.thorg.testsetup.extensions.shouldNotBeEmpty
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotBeEmpty
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class ThorgKernelAsserter(
  private val kernel: ThorgKernel,
) {
  suspend fun noteIdShouldNotExist(id: NoteId) {
    val retrieved = kernel.workspace().noteIdIndex.getById(id)

    if (retrieved != null) {
      throw AssertionError(
        "Expected to not find note with id [$id], but found it: [${retrieved.noteNameLowercase}]",
      )
    }
  }

  /**
   * Performs lookup request for the given note name
   * (verifies that one and only one item is returned).
   *
   * IF note content is provided verifies that the content matches. */
  suspend fun assertOneAndOnlyOneNoteName(
    noteName: String,
    expectedMarkdownContentRaw: String? = null,
  ) {
    // Use lookup and not 'byName' to make sure we are testing the index and not only our
    // name->Note map.
    val noteBundle = lookupByExactNoteName(noteName)

    withClue("Expected one note with name [$noteName], but found [${noteBundle.size}]") {
      noteBundle.asNotes().shouldHaveSize(1)
    }

    val actualNote = noteBundle.asNotes().first()
    actualNote.noteNameOriginalCase.shouldBe(noteName)

    if (expectedMarkdownContentRaw != null) {
      actualNote.markdownContentRaw().shouldBe(expectedMarkdownContentRaw)
    }
  }

  private suspend fun lookupByExactNoteName(noteName: String): FoundNoteBundle =
    kernel
      .lookup(
        LookupRequestUI(
          // Add ^ and $ to make sure we are matching the exact name.
          "^$noteName$",
        ),
      ).noteBundle

  suspend fun assertNotIndexed(
    note: Note
  ) {
    val noteIdIndex = kernel.internalObjects().index.noteIdIndex
    val pathToNoteMap = kernel.internalObjects().index.pathToNoteMap


    val lookedUpFromIndex = lookupByExactNoteName(note.noteNameOriginalCase)
    val byId = noteIdIndex.getById(note.id)
    val byPath = pathToNoteMap.getNoteForFileIfExists(note.filePath)

    if (lookedUpFromIndex.isNotEmpty() || byId != null || byPath != null) {
      val stateAtFailure = buildString {
        appendLine("Expected note to NOT be indexed, but it was found in the index")
        appendLine()
        appendLine("Note details:")
        appendLine("  ID:   ${note.id}")
        appendLine("  Name: ${note.noteNameOriginalCase}")
        appendLine("  Path: ${note.filePath}")
        appendLine()
        appendLine("Index state for this note:")
        appendLine("  By name lookup: ${if (lookedUpFromIndex.isEmpty()) "✓ not found" else "✗ found"}")
        appendLine("  By ID lookup:   ${if (byId == null) "✓ not found" else "✗ found"}")
        appendLine("  By path lookup: ${if (byPath == null) "✓ not found" else "✗ found"}")
        appendLine()
      }

      val delayAfterFailure = 50.milliseconds
      delay(delayAfterFailure)

      val byIdAfterDelay = noteIdIndex.getById(note.id)
      val byPathAfterDelay = pathToNoteMap.getNoteForFileIfExists(note.filePath)
      val lookupAfterDelay = lookupByExactNoteName(note.noteNameOriginalCase)

      val assertionString = buildString {
        appendLine("--------------------------------------------------------------------------------")
        appendLine("## State at failure ")
        appendLine(stateAtFailure)
        appendLine()
        appendLine("### State after [${delayAfterFailure}]")
        appendLine("  By ID lookup:   ${if (byIdAfterDelay == null) "✓ not found after delay" else "✗ STILL found"}")
        appendLine("  By path lookup: ${if (byPathAfterDelay == null) "✓ not found after delay" else "✗ STILL found"}")
        appendLine("  By name lookup: ${if (lookupAfterDelay.isEmpty()) "✓ not found after delay" else "✗ STILL found"}")
      }

      throw AssertionError(assertionString)
    }
  }

  suspend fun assertNoNoteName(noteName: String) {
    val bundle = lookupByExactNoteName(noteName)

    if (bundle.isNotEmpty()) {
      val failMsg =
        "Expected no note with name [$noteName], but found ${bundle.size}," +
          " first found note name: ${bundle.searchResults.first().note.noteNameLowercase}"

      throw AssertionError(failMsg)
    }
  }

  suspend fun isSearchableByString(searchString: String): Boolean {
    val reply = kernel.search(SimpleSearchRequestUI(searchString))

    val foundBundle = reply.noteBundle

    return foundBundle.isNotEmpty()
  }

  suspend fun assertSearchable(searchTestNote: SearchTestNote) {
    val searchRequest = searchTestNote.contentData.quotedSearch

    withClue("Search request should not be empty offending_test_note=[${searchTestNote.file}]") {
      searchRequest.searchString.shouldNotBeEmpty()
    }

    val reply = kernel.search(searchRequest)

    val foundBundle = reply.noteBundle

    foundBundle.shouldNotBeEmpty("Searched for [$searchRequest], from note: [${searchTestNote.file}]")

    foundBundle.asNotes().shouldHaveNoteNames(
      listOf(searchTestNote.noteName),
      "Did not find note names when searching for searchRequest=[$searchRequest] ",
    )
  }

  suspend fun assertNotInIndex(searchTestNote: SearchTestNote) {
    assertNotSearchable(searchTestNote.contentData.quotedSearch)

    assertNotSearchableById(searchTestNote)

    assertNotLookupable(searchTestNote)
  }

  private suspend fun assertNotSearchableById(searchTestNote: SearchTestNote) {
    assertNotSearchable(SimpleSearchRequestUI(searchTestNote.id()))
  }

  private suspend fun assertNotLookupable(searchTestNote: SearchTestNote) {
    val reply = kernel.lookup(LookupRequestUI(searchTestNote.noteName))
    val foundBundle = reply.noteBundle

    // We check for name match instead of just looking whether there is any notes
    // as the note that we deleted could have descendents which would show up
    // when we perform the lookup on their ancestor.
    if (foundBundle.containsNoteWithNameNoCase(searchTestNote.noteName)) {
      throw AssertionError(
        "Found note when looking up noteName=[${searchTestNote.noteName}]",
      )
    }
  }

  private suspend fun assertNotSearchable(searchRequest: SimpleSearchRequestUI) {
    assertNotSearchableByRequest(searchRequest)
  }

  private suspend fun assertNotSearchableByRequest(searchRequest: SimpleSearchRequestUI) {
    val reply = kernel.search(searchRequest)

    val foundBundle = reply.noteBundle

    if (foundBundle.isNotEmpty()) {
      throw AssertionError(
        "Found notes when searching for searchRequest=[$searchRequest] " +
          "but expected not to find any.",
      )
    }
  }

  /** This test will search by REVERSE-ID of the note.
   *
   *  REVERSE_ID is used for modification testing as an easy way to add a
   *  search field that is unique and would not exist prior to the test. */
  suspend fun assertSearchableByReversedID(note: SearchTestNote) {
    val reversedID = note.reverseID()

    val reply = kernel.search(SimpleSearchRequestUI(reversedID))

    val bundle = reply.noteBundle
    try {
      bundle.shouldNotBeEmpty()
      bundle.shouldHaveSize(1)
      bundle.shouldHaveNoteNames(listOf(note.noteName))
    } catch (e: AssertionError) {
      throw AssertionError(
        "Failed when searching for reversed ID [$reversedID] which should be in the note: [${note.file}]",
        e,
      )
    }
  }

  suspend fun assertSearchableByReversedID(note: Note) {
    val reversedID = note.id.reversed()

    val reply = kernel.search(SimpleSearchRequestUI(reversedID))

    val bundle = reply.noteBundle
    try {
      bundle.shouldNotBeEmpty()
      bundle.shouldHaveSize(1)
      bundle.shouldHaveNoteNames(listOf(note.noteNameOriginalCase))
    } catch (e: AssertionError) {
      throw AssertionError(
        "Failed when searching for reversed ID [$reversedID] which should be in the note: [${note.file}]",
        e,
      )
    }
  }

  suspend fun assertNotSearchableByReversedID(note: Note) {
    val reversedID = note.id.reversed()

    val reply = kernel.search(SimpleSearchRequestUI(reversedID))

    val bundle = reply.noteBundle

    if (bundle.isNotEmpty()) {
      throw AssertionError(
        "Found note when searching by reversed_id=[$reversedID] while expecting " +
          "not to find any results for this reverse id.",
      )
    }
  }

  suspend fun assertSearchableById(note: Note) = assertSearchableById(note.id)

  suspend fun assertSearchableById(id: String) {
    val reply = kernel.search(SimpleSearchRequestUI(id))

    val bundle = reply.noteBundle
    try {
      bundle.shouldNotBeEmpty()
      bundle.shouldHaveSize(1)
    } catch (e: AssertionError) {
      throw AssertionError(
        "Failed when searching for id [$id]",
        e,
      )
    }
  }

  suspend fun assertNotSearchableById(note: Note) = assertNotSearchableById(note.id)

  suspend fun assertNotSearchableById(id: String) {
    val reply = kernel.search(SimpleSearchRequestUI(id))

    val bundle = reply.noteBundle

    if (bundle.isNotEmpty()) {
      throw AssertionError(
        "Found note when searching by id=[$id] while expecting " +
          "not to find any results for this id.",
      )
    }
  }

  suspend fun assertNotSearchableByReverseId(note: SearchTestNote) {
    val reversedID = note.reverseID()

    val reply = kernel.search(SimpleSearchRequestUI(reversedID))

    val bundle = reply.noteBundle

    val copyOfFile =
      note.file.copyTo(
        tmpTestDir().mkdirs().resolve(note.file.name).path,
        shouldOverwrite = false,
      )

    if (bundle.isNotEmpty()) {
      throw AssertionError(
        MessageWithValues(
          "Found note when searching by reversed_id=[$reversedID] while expecting " +
            "not to find any results for this reverse id.",
          Val(note.id(), ValType.NOTE_ID),
          Val(copyOfFile, ValType.FILE, "copy-of-offending-note"),
        ).toString(),
      )
    }
  }

  suspend fun assertGetDescendentsContainsReverseIdInSelf(note: SearchTestNote) {
    val reply =
      kernel.workspace().traverser().descendents(
        DescendentsRequest(note.id(), includeSelf = true, includeStubs = false),
      )

    val found = reply.descendentsDFS.filter { it.id == note.id() }.single()

    found.markdownContentRaw() shouldContain note.reverseID()
  }

  suspend fun noteWithIdExistsInKernel(noteId: String) {
    val note =
      this.kernel
        .workspace()
        .noteIdIndex
        .getById(noteId)

    if (note == null) {
      throw AssertionError("Could not find note with id [$noteId]")
    }
  }
}
