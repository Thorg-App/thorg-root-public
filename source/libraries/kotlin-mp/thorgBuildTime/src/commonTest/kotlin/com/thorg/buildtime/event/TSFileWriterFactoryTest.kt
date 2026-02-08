package com.thorg.buildtime.event

import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.test.mock.Mocker
import com.thorg.buildtime.event.impl.EventTSFileWriter
import com.thorg.buildtime.event.impl.EventTypeTSFileWriter
import com.thorg.buildtime.event.impl.TSFileWriterFactoryImpl
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.beInstanceOf

class TSFileWriterFactoryTest :
  DescribeSpec({

    // Common setup for the tests
    val mockEventTypeFilePath = Mocker.mock<FilePath>()
    val mockEventFilePath = Mocker.mock<FilePath>()
    val mockEventTypeFile = Mocker.mock<File>()
    val mockEventFile = Mocker.mock<File>()
    val eventTypePlaceholderContent = "event type placeholder"
    val eventPlaceholderContent = "event placeholder"

    beforeContainer {
      // Common mocks for reading template file contents
      Mocker.every { mockEventTypeFilePath.toFile() } returns mockEventTypeFile
      Mocker.every { mockEventFilePath.toFile() } returns mockEventFile
      Mocker.every { mockEventTypeFile.readText() } returns eventTypePlaceholderContent
      Mocker.every { mockEventFile.readText() } returns eventPlaceholderContent
    }

    describe("TSFileWriterFactoryImpl") {
      val factory = TSFileWriterFactoryImpl()

      it("readPlaceHolderFromTemplate returns the text from an expected file") {
        val expectedText = "Expected placeholder text"
        val filePath = Mocker.mock<FilePath>()
        val file = Mocker.mock<File>()
        Mocker.every { filePath.toFile() } returns file
        Mocker.every { file.readText() } returns expectedText

        val placeholderText = factory.readPlaceholderFromTemplate(filePath)

        placeholderText shouldBe expectedText
      }

      it("getTSFileWriterForClass returns the expected class") {
        val eventTypeWriter = factory.getTSFileWriterForClass(EventTypeTSFileWriter::class)
        eventTypeWriter should beInstanceOf<EventTypeTSFileWriter>()

        val eventWriter = factory.getTSFileWriterForClass(EventTSFileWriter::class)
        eventWriter should beInstanceOf<EventTSFileWriter>()
      }

      it("throws IllegalArgumentException if an unsupported class is passed") {
        val unsupportedClass = String::class

        val exception =
          shouldThrow<IllegalArgumentException> {
            factory.getTSFileWriterForClass(unsupportedClass)
          }

        exception.message shouldContain "No TSFileWriter found for class"
      }
    }
  })
