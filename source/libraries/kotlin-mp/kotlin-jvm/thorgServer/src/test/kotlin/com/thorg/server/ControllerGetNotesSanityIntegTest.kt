package com.thorg.server

import com.thorg.serverClient.noteClient.GetClientNotes
import com.thorg.serverClient.noteClient.GetNoteClientNotePreviews
import com.thorg.serverInterface.data.request.*
import com.thorg.testdata.SubmoduleMarkdownFiles
import com.thorg.testsetup.data.SearchTestNote
import com.thorg.testsetup.data.id
import com.thorg.thorg.serverInterface.data.reply.NotesApiReply
import com.thorg.thorg.serverInterface.data.reply.NotesPreviewApiReply
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

@MicronautTest
class
ControllerGetNotesSanityIntegTest {
  @Inject
  lateinit var getNotesClient: GetClientNotes

  @Inject
  lateinit var getNotePreviwsClient: GetNoteClientNotePreviews

  @Inject
  lateinit var micronautTestWorkspace: MicronautTestWorkspace

  @Test
  fun bySimpleSearch() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      // Make the request for the root note
      getNotePreviwsClient
        .bySearch(
          SearchApiRequest(
            testNote.contentData.quotedSearch.searchString,
          ),
        ).assertNoteIsFoundInResponse(testNote)
    }

  @Test
  fun byId() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      getNotesClient
        .byId(
          ByIdApiRequest(id = testNote.id()),
        ).assertNoteIsFoundInResponse(testNote)
    }

  @Test
  fun withContext() =
    runBlocking<Unit> {
      val testData = SubmoduleMarkdownFiles.FOR_CONTEXT_TEST
      val response =
        getNotesClient
          .byId(
            ByIdApiRequest(id = testData.noteId),
          )

      val actual = response.notes.single()
      actual.note.context shouldNotBe null
    }

  @Test
  fun byExactName() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      getNotesClient
        .byExactName(ByExactNameApiRequest(noteName = testNote.noteName))
        .assertNoteIsFoundInResponse(testNote)
    }

  @Test
  fun byLookup() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      getNotePreviwsClient
        .byLookup(LookupApiRequest(lookupString = testNote.noteName))
        .assertNoteIsFoundInResponse(testNote)
    }

  @Test
  fun getChildren() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      getNotesClient
        .getChildren(GetChildrenApiRequest(noteName = testNote.noteName))
        .also { response ->
          withClue("THEN the response from getChildren should not be null") {
            response shouldNotBe null
          }
        }
    }

  @Test
  fun getDescendentsById() =
    runBlocking<Unit> {
      val testNote = getTestNote()

      getNotesClient
        .getDescendentsById(GetDescendentsByIdApiRequest(id = testNote.id()))
        .also { response ->
          withClue("THEN the response from getDescendents should not be null") {
            response shouldNotBe null
          }
        }
    }

  @Test
  fun byPath() =
    runBlocking<Unit> {
      val testNote = getTestNote()
      // The path would be available in the test environment
      val notePath = testNote.file.path.absoluteNormalizedPathStr

      getNotesClient
        .byPath(ByPathApiRequest(notePath = notePath))
        .also { response ->
          withClue("THEN the response from byPath should not be null") {
            response shouldNotBe null
            response.toString() shouldContain testNote.id()
          }
        }
    }

  private fun getTestNote() = micronautTestWorkspace.copied.searchTestNotes.first()
}

fun NotesApiReply.assertNoteIsFoundInResponse(testNote: SearchTestNote): NotesApiReply {
  val expectedId = testNote.id()

  // Just verify we get a response, without asserting on the content
  withClue("THEN the response from byExactName should contain $expectedId") {
    this shouldNotBe null
    this.toString() shouldContain expectedId
  }

  return this
}

fun NotesPreviewApiReply.assertNoteIsFoundInResponse(testNote: SearchTestNote): NotesPreviewApiReply {
  val expectedId = testNote.id()

  // Just verify we get a response, without asserting on the content
  withClue("THEN the response from byExactName should contain $expectedId") {
    this shouldNotBe null
    this.toString() shouldContain expectedId
  }

  return this
}
