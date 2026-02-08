package com.thorg.core.mutate.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.test.mock.Mocker.Companion.clearMocks
import com.asgard.test.mock.Mocker.Companion.coEvery
import com.asgard.test.mock.Mocker.Companion.every
import com.asgard.test.mock.Mocker.Companion.mock
import com.asgard.test.mock.Mocker.Companion.slot
import com.asgard.test.mock.Mocker.Companion.spy
import com.asgard.test.mock.Mocker.Companion.verify
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.BasicNoteMetadata
import com.thorg.core.data.BasicNoteMetadataFormatter
import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteSupportProviders
import com.thorg.core.data.core.NoteSupportProvidersWithoutNameIndex
import com.thorg.core.exception.NoteCreationFailedException
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.core.mutate.NoteFileWriter
import com.thorg.core.mutate.newNote.impl.NewNoteFactoryImpl
import com.thorg.core.util.NoteIdGenerator
import com.thorg.core.visitHistory.RecentlyCreatedNoteTracker
import com.thorg.testsetup.VaultMocker
import com.thorg.testsetup.extensions.mock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.equals.shouldBeEqual

class NewNoteFactoryImplTest :
  AsgardDescribeSpec({

    val mockNoteIdGenerator = mock<NoteIdGenerator>()
    val mockBasicNoteMetadataFormatter = mock<BasicNoteMetadataFormatter>()
    val markdownFrontmatterRejoiner = FrontMatterProcessor(yamlMapper())
    val mockNoteWriter = mock<NoteFileWriter>()

    val mockVault = VaultMocker.mockVault()
    val frontMatter = FrontMatter(InternalYamlMap(emptyMap()))

    val testNoteName = "testNoteName"
    val testRawNoteContent = "testRawNoteContent"
    val uniqueNoteId = "uniqueNoteId"

    val basicNoteMetaData =
      BasicNoteMetadata(
        fileNameWithoutExtension = testNoteName,
        fileNameWithoutExtensionLowercase = testNoteName.lowercase(),
        fileNameWithExtension = "$testNoteName.md",
        fullFilePath = "fullFilePath",
        title = "title",
        parentNoteNameLowercase = "parentNoteNameLowercase",
      )

    every {
      mockBasicNoteMetadataFormatter.formatFileInfoFromNoteName(testNoteName, mockVault)
    } returns basicNoteMetaData

    every { mockNoteIdGenerator.generateUniqueNoteId(any(), any()) } returns uniqueNoteId

    val mockContextResolver = mock<ContextResolver>()
    val mockRecentlyCreatedNoteTracker = mock<RecentlyCreatedNoteTracker>()
    val newNoteFactory =
      spy<NewNoteFactoryImpl>(
        NewNoteFactoryImpl(
          outFactory = outFactory,
          noteIdGenerator = mockNoteIdGenerator,
          basicNoteMetadataFormatter = mockBasicNoteMetadataFormatter,
          markdownFrontmatterRejoiner = markdownFrontmatterRejoiner,
          noteWriter = mockNoteWriter,
          noteSupportProviders =
            NoteSupportProviders(
              noteNameIndex =
                NoteNameIndex.standard(
                  outFactory,
                  NoteSupportProvidersWithoutNameIndex.mock(true),
                ),
              contextResolver = mockContextResolver,
              linkIndex = mock(),
              visitHistoryCacheReader = mock(),
            ),
          recentlyCreatedNoteTracker = mockRecentlyCreatedNoteTracker,
        ),
      )

    describe("createNewNote") {

      beforeEach {
        clearMocks(newNoteFactory, mockNoteWriter, mockRecentlyCreatedNoteTracker)
        // Default stub for tracking note creation (suspend function)
        coEvery { mockRecentlyCreatedNoteTracker.recordNoteCreated(any()) } returns Unit
      }

      it("does not write to file if requested file already exists") {
        every {
          newNoteFactory.verifyFileDoesNotExistOrThrow(any(), any())
        } throws
          NoteCreationFailedException(
            MessageWithValues(
              "Forcing file writing to fail because file already exists.",
            ),
          )

        shouldThrow<NoteCreationFailedException> {
          newNoteFactory.createNewNote(
            noteName = testNoteName,
            rawNoteContent = testRawNoteContent,
            optionalFrontMatter = frontMatter,
            vault = mockVault,
          )
        }
        verify({ mockNoteWriter.writeToFile(any()) }, 0)
      }

      it("throws an exception if file write fails") {
        every {
          newNoteFactory.verifyFileDoesNotExistOrThrow(any(), any())
        } returns Unit

        every {
          mockNoteWriter.writeToFile(any())
        } throws
          NoteCreationFailedException(
            MessageWithValues(
              "Forcing file writing to fail.",
            ),
          )

        shouldThrow<NoteCreationFailedException> {
          newNoteFactory.createNewNote(
            noteName = testNoteName,
            rawNoteContent = testRawNoteContent,
            optionalFrontMatter = frontMatter,
            vault = mockVault,
          )
        }
      }

      it("writes to file and returns expected Note if no exception is throw") {
        every {
          newNoteFactory.verifyFileDoesNotExistOrThrow(any(), any())
        } returns Unit

        every {
          mockNoteWriter.writeToFile(any())
        } returns mock<File>()

        val newNote =
          newNoteFactory.createNewNote(
            noteName = testNoteName,
            rawNoteContent = testRawNoteContent,
            optionalFrontMatter = frontMatter,
            vault = mockVault,
          )

        val noteSlot = slot<Note>()

        verify({ mockNoteWriter.writeToFile(capture(noteSlot)) }, 1)

        noteSlot.captured.id shouldBeEqual uniqueNoteId
        noteSlot.captured.noteNameLowercase shouldBeEqual testNoteName.lowercase()
        noteSlot.captured.fullFilePathStr?.shouldBeEqual(basicNoteMetaData.fullFilePath)

        newNote.id shouldBeEqual uniqueNoteId
        newNote.noteNameLowercase shouldBeEqual testNoteName.lowercase()
        newNote.fullFilePathStr?.shouldBeEqual(basicNoteMetaData.fullFilePath)
      }

      it("generates frontmatter with id before title") {
        every {
          newNoteFactory.verifyFileDoesNotExistOrThrow(any(), any())
        } returns Unit

        every {
          mockNoteWriter.writeToFile(any())
        } returns mock<File>()

        newNoteFactory.createNewNote(
          noteName = testNoteName,
          rawNoteContent = testRawNoteContent,
          optionalFrontMatter = frontMatter,
          vault = mockVault,
        )

        val noteSlot = slot<Note>()
        verify({ mockNoteWriter.writeToFile(capture(noteSlot)) }, 1)

        val frontMatterKeys =
          noteSlot.captured.frontMatter.data.value.keys
            .filterIsInstance<InternalYamlLiteral>()
            .map { it.value }

        val idIndex = frontMatterKeys.indexOf("id")
        val titleIndex = frontMatterKeys.indexOf("title")

        (idIndex < titleIndex) shouldBeEqual true
      }
    }
  })
