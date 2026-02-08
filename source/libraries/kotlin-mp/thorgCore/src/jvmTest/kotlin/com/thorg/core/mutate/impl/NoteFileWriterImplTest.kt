package com.thorg.core.mutate.impl

import com.asgard.core.file.File
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.system
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.impl.TestReaderImpl.Companion.readTestFile
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.Constants.EnvironmentVariables.Companion.THORG_ROOT
import com.thorg.core.index.NoteTestUtil
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.equals.shouldBeEqual
import kotlinx.coroutines.delay

@OptIn(ExperimentalKotest::class)
class NoteFileWriterImplTest :
  AsgardDescribeSpec({
    describe("NoteWriterImplTest") {
      val thorgRootPath =
        system().getEnvVariable(THORG_ROOT)
          ?: throw IllegalStateException("$THORG_ROOT environment variable is not set")
      val workspacePath =
        filePath(thorgRootPath, "source", "libraries", "kotlin-mp", "thorgCore", "src", "jvmTest", "resources")
          .absoluteNormalizedPathStr
      val vaultFolderName = "NoteWriterImplTest"

      val noteToWrite =
        NoteTestUtil.createSingleTestNote(
          outFactory,
          workspacePath,
          vaultFolderName,
          noteName = "note-writer.test.note",
          noteId = "12345678",
        )

      val modifiedNoteToWrite =
        NoteTestUtil.createSingleTestNote(
          outFactory,
          workspacePath,
          vaultFolderName,
          noteName = "note-writer.test.note-modified",
          noteId = "12345678",
        )

      val noteWriter = NoteFileWriterImpl()

      describe("writeToFile").config(enabledIf = { isIntegTestEnabled() }) {
        it("should write the expected note to the file") {

          noteToWrite.filePath.toFile().delete()

          val writtenFile = noteWriter.writeToFile(noteToWrite)

          waitForFileToExistOrFail(writtenFile, 1000, 100)

          verifyFileContents(
            "$vaultFolderName/note-writer.test.note.md",
            "$vaultFolderName/expected-note-to-write.md",
          )
        }
      }

      describe("updateAndWriteToFile").config(enabledIf = { isIntegTestEnabled() }) {
        it("should update the note content and write the modified note to the file") {

          modifiedNoteToWrite.filePath.toFile().delete()

          val updatedFile =
            noteWriter.updateNoteContentAndWriteToFile(
              modifiedNoteToWrite,
              NoteTestUtil.getModifiedRawMarkdownForTestNote(),
            )

          waitForFileToExistOrFail(updatedFile, 1000, 100)

          verifyFileContents(
            "$vaultFolderName/note-writer.test.note-modified.md",
            "$vaultFolderName/expected-note-to-write-modified.md",
          )
        }
      }
    }
  }) {
  companion object {
    private fun verifyFileContents(
      actualFilePath: String,
      expectedFilePath: String,
    ) {
      val actualFile = readTestFile(actualFilePath, NoteFileWriterImplTest::class)
      val expectedFile = readTestFile(expectedFilePath, NoteFileWriterImplTest::class)

      actualFile shouldBeEqual expectedFile
    }

    private suspend fun waitForFileToExistOrFail(
      file: File,
      timeoutMillis: Long = 1000,
      pollIntervalMillis: Long = 100,
    ) {
      val startTime = system().currentTimeMillis()
      while (!file.exists()) {
        if (System.currentTimeMillis() - startTime > timeoutMillis) {
          throw AssertionError("File did not exist after $timeoutMillis milliseconds")
        }
        delay(pollIntervalMillis)
      }
    }
  }
}
