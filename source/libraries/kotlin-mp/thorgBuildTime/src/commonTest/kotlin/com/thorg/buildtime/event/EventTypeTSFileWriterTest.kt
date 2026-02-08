package com.thorg.buildtime.event

import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.test.mock.Mocker
import com.thorg.buildtime.event.impl.EventTSFileWriter
import com.thorg.buildtime.event.impl.EventTypeTSFileWriter
import com.thorg.core.orchestration.events.EventType
import io.kotest.core.spec.style.DescribeSpec
import kotlin.test.assertTrue

class EventTypeTSFileWriterTest :
  DescribeSpec({

    val templateFilePath = Mocker.mock<FilePath>()
    val filePath = Mocker.mock<FilePath>()
    val file = Mocker.mock<File>()
    val templateContent = "member declaration placeholder"
    val memberDeclarationPlaceholder = "member declaration placeholder"
    val testEventType1 = EventType.TestEventFromJSSide
    val testEventType2 = EventType.HierarchyIsReady

    val typesUnderTest =
      listOf(
        Pair(
          EventTypeTSFileWriter::class,
          "\tpublic static readonly {{TestEventType}} = new EventType({{TestEvent}})",
        ),
        Pair(
          EventTSFileWriter::class,
          "export const {{TestEvent}}: Event = { eventType: EventType.{{TestEventType}} }",
        ),
      )

    fun getExpectedMemberDeclaration(
      templateStr: String,
      member: EventType,
    ): String? =
      member.eventPayloadClass.simpleName?.let {
        templateStr
          .replace("{{TestEventType}}", member.name)
          .replace("{{TestEvent}}", it)
      }

    typesUnderTest.forEach { typeUnderTest ->

      val classUnderTest = typeUnderTest.first
      val memberTemplate = typeUnderTest.second

      describe("Tests for ${classUnderTest.simpleName}") {

        val expectedMemberDeclaration =
          getExpectedMemberDeclaration(memberTemplate, testEventType1) +
            "\n" +
            getExpectedMemberDeclaration(memberTemplate, testEventType2)

        Mocker.every { templateFilePath.toFile() } returns file
        Mocker.every { file.readText() } returns templateContent
        Mocker.every { filePath.toFile() } returns file

        val writer =
          classUnderTest.constructors.first().call(
            templateFilePath,
            memberDeclarationPlaceholder,
          ) as AbstractEventTSFileWriter

        it("writes the expected members to a file when added") {
          val expectedFileContent = templateContent.replace(memberDeclarationPlaceholder, expectedMemberDeclaration)
          Mocker.every { file.writeText(expectedFileContent) } returns file

          writer.addMembers(listOf(testEventType1, testEventType2))
          writer.writeToFile(filePath)

          Mocker.verify({ file.writeText(expectedFileContent) })
        }

        it("formatMemberDeclaration returns the expected format") {
          val expectedFormat = getExpectedMemberDeclaration(memberTemplate, testEventType1)

          val format = writer.formatMemberDeclaration(testEventType1)

          assertTrue { format == expectedFormat }
        }
      }
    }
  })
