package com.thorg.server

import com.thorg.serverClient.noteClient.GetNoteIdsClient
import com.thorg.testsetup.data.id
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import java.io.File

@MicronautTest
class ControllerNoteIdSanityIntegTest {
  @Inject
  lateinit var getNoteIdsClient: GetNoteIdsClient

  @Inject
  lateinit var micronautTestWorkspace: MicronautTestWorkspace

  @Test
  fun getIdByPath() =
    runBlocking<Unit> {
      val testNote = getTestNote()
      val notePath = testNote.file.path.absoluteNormalizedPathStr

      val response = getNoteIdsClient.getIdByPath(notePath)

      withClue("THEN the response should contain the note ID") {
        response shouldNotBe null
        response.id shouldBe testNote.id()
      }
    }

  @Test
  fun getIdByPathOrNull_whenNoteExists() =
    runBlocking<Unit> {
      val testNote = getTestNote()
      val notePath = testNote.file.path.absoluteNormalizedPathStr

      val response = getNoteIdsClient.getIdByPathOrNull(notePath)

      withClue("THEN the response should contain the note ID and null reason") {
        response shouldNotBe null
        response.id shouldBe testNote.id()
        response.reason shouldBe null
      }
    }

  @Test
  fun getIdByPathOrNull_whenFileExistsButIsNotNote() =
    runBlocking<Unit> {
      // Create a non-note file in the same directory as existing notes (e.g., .txt file)
      val testNote = getTestNote()
      val noteFilePath = testNote.file.path.absoluteNormalizedPathStr
      val noteDir = File(noteFilePath).parentFile
      val nonNoteFile = File(noteDir, "test-file.txt")
      nonNoteFile.writeText("This is not a markdown note")
      val nonNotePath = nonNoteFile.absolutePath

      val response = getNoteIdsClient.getIdByPathOrNull(nonNotePath)

      withClue("THEN the response should have null ID and reason explaining why") {
        response shouldNotBe null
        response.id shouldBe null
        response.reason shouldContain "Note not found for path"
        response.reason shouldContain nonNotePath
      }
    }

  @Test
  fun getIdByPathOrNull_whenFileDoesNOTExistsButIsNotNote() =
    runBlocking<Unit> {
      val path = "/random-file-that-does-not-eixst-test-file.txt"
      val response =
        getNoteIdsClient.getIdByPathOrNull(path)

      withClue("THEN the response should have null ID and reason explaining why") {
        response shouldNotBe null
        response.id shouldBe null
        response.reason shouldContain "Note not found for path"
        response.reason shouldContain path
      }
    }

  @Test
  fun getAllIds() =
    runBlocking<Unit> {
      val response = getNoteIdsClient.getAllIds()

      withClue("THEN the response should contain IDs") {
        response shouldNotBe null
        response.ids.size shouldNotBe 0
      }
    }

  private fun getTestNote() = micronautTestWorkspace.copied.searchTestNotes.first()
}
